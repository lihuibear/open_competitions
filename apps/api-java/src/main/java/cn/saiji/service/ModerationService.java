package cn.saiji.service;

import cn.saiji.entity.SensitiveWord;
import cn.saiji.entity.WordLevel;
import cn.saiji.repo.SensitiveWordRepo;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

/** 无模型评论审核引擎：归一化变体对抗 → 敏感词 DFA → 正则规则 → 频率/重复限制 */

@Service
public class ModerationService {

  private static final Map<String, String> TRAD = Map.ofEntries(
      Map.entry("國", "国"), Map.entry("廢", "废"), Map.entry("腦", "脑"), Map.entry("們", "们"),
      Map.entry("麼", "么"), Map.entry("後", "后"), Map.entry("機", "机"), Map.entry("學", "学"),
      Map.entry("賽", "赛"), Map.entry("騙", "骗"), Map.entry("壓", "压"), Map.entry("壞", "坏"),
      Map.entry("藥", "药"), Map.entry("煙", "烟"));

  private static final Map<String, String> ALIAS = new HashMap<>(Map.ofEntries(
      Map.entry("vx", "微信"), Map.entry("v信", "微信"), Map.entry("威信", "微信"),
      Map.entry("徽信", "微信"), Map.entry("weixin", "微信"),
      Map.entry("扣扣", "qq"), Map.entry("企鹅", "qq"), Map.entry("企鵝", "qq")));

  private static final Pattern SEP = Pattern.compile(
      "[\\s.,*_\\-—~·/\\\\|()（）<>《》「」『』\"'“”‘’!！？?；;：:#+]+");
  private static final Pattern FULLWIDTH = Pattern.compile("[\\uff01-\\uff5e]");
  private static final Pattern REPEAT = Pattern.compile("(.)\\1+");

  private static final List<String> URL_WHITE = List.of(
      "noi.cn", "ccf.org.cn", "cms.org.cn", "mcm.edu.cn", "fltrp.com",
      "lanqiaoqingshao.cn", "maa.org", "icpc.global");

  private static final Pattern URL_RE = Pattern.compile("(?:https?://|www\\.)[^\\s，。；]+", Pattern.CASE_INSENSITIVE);
  private static final Pattern CONTACT_QQ = Pattern.compile("(?:加|联系|咨询|找)[^\\d]{0,8}(?:qq|扣扣|企鹅)?\\s*\\d{5,12}", Pattern.CASE_INSENSITIVE);
  private static final Pattern PHONE = Pattern.compile("1[3-9]\\d{9}");
  private static final Pattern PHONE_CTX = Pattern.compile("加|联系|私|咨询|微信|vx", Pattern.CASE_INSENSITIVE);
  private static final Pattern SPAM = Pattern.compile("(.)\\1{9,}");

  private static final Map<String, String> LVN = Map.of(
      "BLOCK", "直接屏蔽", "REPLACE", "打码发布", "REVIEW", "转人工复核");

  public record Hit(String w, String lv, String cat) {}

  public record Result(String decision, String masked, List<Map<String, Object>> audit, List<Hit> hits) {}

  /** trie 节点：子节点表 + 命中信息（"$" 键） */
  private Map<String, Object> trie = null;
  private int wordsVersion = -1;
  private final Map<Integer, List<Long>> rateTimes = new HashMap<>();
  private final Map<Integer, List<RecentText>> recentTexts = new HashMap<>();

  private record RecentText(String text, long ts) {}

  private final SensitiveWordRepo words;

  public ModerationService(SensitiveWordRepo words) {
    this.words = words;
  }

  static String normalize(String s) {
    String t = s.toLowerCase();
    StringBuffer sb = new StringBuffer();
    Matcher fw = FULLWIDTH.matcher(t);
    while (fw.find()) {
      char ch = fw.group().charAt(0);
      fw.appendReplacement(sb, Matcher.quoteReplacement(String.valueOf((char) (ch - 0xfee0))));
    }
    fw.appendTail(sb);
    t = sb.toString().replace('\u3000', ' ');
    for (Map.Entry<String, String> e : TRAD.entrySet()) t = t.replace(e.getKey(), e.getValue());
    t = SEP.matcher(t).replaceAll("");
    t = REPEAT.matcher(t).replaceAll("$1");
    for (Map.Entry<String, String> e : ALIAS.entrySet()) t = t.replace(e.getKey(), e.getValue());
    return t;
  }

  private synchronized void ensureTrie() {
    List<SensitiveWord> all = words.findByEnabledTrue();
    if (trie != null && all.size() == wordsVersion) return;
    @SuppressWarnings("unchecked")
    Map<String, Object> root = new HashMap<>();
    for (SensitiveWord w : all) {
      String n = normalize(w.getWord());
      @SuppressWarnings("unchecked")
      Map<String, Object> node = root;
      for (char ch : n.toCharArray()) {
        @SuppressWarnings("unchecked")
        Map<String, Object> next = (Map<String, Object>) node.get(String.valueOf(ch));
        if (next == null) {
          next = new HashMap<>();
          node.put(String.valueOf(ch), next);
        }
        node = next;
      }
      node.put("$", new Hit(w.getWord(), w.getLevel().name(), w.getCategory()));
    }
    trie = root;
    wordsVersion = all.size();
  }

  public synchronized void invalidate() {
    trie = null;
  }

  @SuppressWarnings("unchecked")
  private List<Hit> scan(String text) {
    ensureTrie();
    String n = normalize(text);
    List<Hit> hits = new ArrayList<>();
    for (int i = 0; i < n.length(); i++) {
      Map<String, Object> node = (Map<String, Object>) trie.get(String.valueOf(n.charAt(i)));
      int j = i + 1;
      int lastEnd = -1;
      Hit lastHit = null;
      while (node != null) {
        if (node.containsKey("$")) {
          lastEnd = j;
          lastHit = (Hit) node.get("$");
        }
        if (j >= n.length()) break;
        Object next = node.get(String.valueOf(n.charAt(j)));
        if (next == null) break;
        node = (Map<String, Object>) next;
        j++;
      }
      if (lastHit != null) {
        hits.add(lastHit);
        i = lastEnd - 1;
      }
    }
    return hits;
  }

  record RxHit(String rule, String lv, String note) {}

  private List<RxHit> regexCheck(String text) {
    List<RxHit> hits = new ArrayList<>();
    Matcher m = URL_RE.matcher(text);
    while (m.find()) {
      String u = m.group();
      String host = u.replaceFirst("(?i)^https?://", "").replaceFirst("(?i)^www\\.", "")
          .split("[/?#]")[0].toLowerCase();
      boolean ok = URL_WHITE.stream().anyMatch(w -> host.equals(w) || host.endsWith("." + w));
      if (!ok) hits.add(new RxHit("外链检测", "REVIEW", "非白名单域名 " + host));
    }
    if (CONTACT_QQ.matcher(text).find()) {
      hits.add(new RxHit("联系方式引流", "REVIEW", "上下文含“加/联系”+QQ 号"));
    }
    if (PHONE.matcher(text).find() && PHONE_CTX.matcher(text).find()) {
      hits.add(new RxHit("联系方式引流", "REVIEW", "疑似手机号引流"));
    }
    if (SPAM.matcher(text).find()) {
      hits.add(new RxHit("刷屏检测", "BLOCK", "单字符连续重复 10 次以上"));
    }
    return hits;
  }

  private String maskWords(String text, List<Hit> hits) {
    String out = text;
    for (Hit h : hits) {
      if (!"REPLACE".equals(h.lv())) continue;
      StringBuilder re = new StringBuilder();
      for (char c : h.w().toCharArray()) {
        if (re.length() > 0) re.append("[\\s._*·\\-]*");
        re.append(Pattern.quote(String.valueOf(c))).append('+');
      }
      Matcher m = Pattern.compile(re.toString(), Pattern.CASE_INSENSITIVE).matcher(out);
      StringBuffer sb = new StringBuffer();
      while (m.find()) {
        m.appendReplacement(sb, Matcher.quoteReplacement("*".repeat(m.group().length())));
      }
      m.appendTail(sb);
      out = sb.toString();
    }
    return out;
  }

  private String rateLimit(int userId, String text) {
    long now = System.currentTimeMillis();
    List<Long> times = rateTimes.computeIfAbsent(userId, k -> new ArrayList<>());
    times.removeIf(t -> now - t >= 60_000);
    List<RecentText> recent = recentTexts.computeIfAbsent(userId, k -> new ArrayList<>());
    recent.removeIf(x -> now - x.ts() >= 10 * 60_000);
    String blocked = "";
    if (times.size() >= 3) {
      blocked = "触发频率限制：1 分钟内超过 3 条";
    } else {
      String n1 = normalize(text);
      for (RecentText x : recent) {
        if (normalize(x.text()).equals(n1)) {
          blocked = "10 分钟内重复内容";
          break;
        }
      }
    }
    times.add(now);
    recent.add(new RecentText(text, now));
    return blocked;
  }

  public Result moderate(String text, int userId, boolean skipRate) {
    List<Hit> hits = scan(text);
    List<RxHit> rx = regexCheck(text);

    List<Map<String, Object>> audit = new ArrayList<>();
    audit.add(line("第 1 层 · 文本归一化（变体对抗）", true,
        "全角→半角 / 繁→简 / 去间隔符 / 折叠重复字 / 别名归一（vx→微信 等）"));
    audit.add(line("第 2 层 · 敏感词 DFA 自动机", hits.isEmpty(),
        hits.isEmpty() ? "词库未命中"
            : "命中 " + hits.stream().map(h -> "「" + h.w() + "」(" + h.cat() + "·" + LVN.getOrDefault(h.lv(), h.lv()) + ")")
                .reduce((a, b) -> a + "，" + b).orElse("")));
    audit.add(line("第 3 层 · 正则规则", rx.isEmpty(),
        rx.isEmpty() ? "外链白名单/联系方式/刷屏，未命中"
            : "命中 " + rx.stream().map(r -> r.rule() + "：" + r.note())
                .reduce((a, b) -> a + "，" + b).orElse("")));

    String rateBlocked = "";
    int rateCount = 1;
    if (!skipRate) {
      rateBlocked = rateLimit(userId, text);
    }
    audit.add(line("第 4 层 · 频率与行为", rateBlocked.isEmpty(),
        !rateBlocked.isEmpty() ? rateBlocked
            : (skipRate ? "测试模式（不计数）" : "正常（1 分钟内 " + rateCount + "/3 条）")));

    String decision = "pass";
    boolean block = hits.stream().anyMatch(h -> "BLOCK".equals(h.lv()))
        || rx.stream().anyMatch(r -> "BLOCK".equals(r.lv()))
        || !rateBlocked.isEmpty();
    boolean review = hits.stream().anyMatch(h -> "REVIEW".equals(h.lv())) || !rx.isEmpty();
    boolean replace = hits.stream().anyMatch(h -> "REPLACE".equals(h.lv()));
    if (block) decision = "block";
    else if (review) decision = "review";
    else if (replace) decision = "replace";

    return new Result(decision, maskWords(text, hits), audit, hits);
  }

  private Map<String, Object> line(String layer, boolean ok, String note) {
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("layer", layer);
    m.put("ok", ok);
    m.put("note", note);
    return m;
  }

  public static String hitNote(List<Hit> hits) {
    if (hits.isEmpty()) return null;
    return "机审：" + hits.stream().map(h -> "「" + h.w() + "」(" + LVN.getOrDefault(h.lv(), h.lv()) + ")")
        .reduce((a, b) -> a + "，" + b).orElse("");
  }
}
