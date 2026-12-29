package cn.saiji.service;

import cn.saiji.config.GlobalExceptionHandler.ApiException;
import cn.saiji.entity.AuditLog;
import cn.saiji.entity.CatType;
import cn.saiji.entity.Category;
import cn.saiji.entity.Comment;
import cn.saiji.entity.CommentStatus;
import cn.saiji.entity.Competition;
import cn.saiji.entity.CompetitionCategory;
import cn.saiji.entity.Correction;
import cn.saiji.entity.CorStatus;
import cn.saiji.entity.SensitiveWord;
import cn.saiji.entity.Submission;
import cn.saiji.entity.SubStatus;
import cn.saiji.entity.User;
import cn.saiji.repo.AuditLogRepo;
import cn.saiji.repo.CategoryRepo;
import cn.saiji.repo.CommentRepo;
import cn.saiji.repo.CompetitionCategoryRepo;
import cn.saiji.repo.CompetitionRepo;
import cn.saiji.repo.CorrectionRepo;
import cn.saiji.repo.SensitiveWordRepo;
import cn.saiji.repo.SubmissionRepo;
import cn.saiji.repo.UserRepo;
import cn.saiji.util.AppUtil;
import com.fasterxml.jackson.databind.JsonNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

  private final CompetitionRepo comps;
  private final CompetitionCategoryRepo compCats;
  private final CategoryRepo categories;
  private final SubmissionRepo subs;
  private final CorrectionRepo cors;
  private final CommentRepo comments;
  private final SensitiveWordRepo words;
  private final UserRepo users;
  private final AuditLogRepo logs;
  private final NotificationsService notifications;
  private final ModerationService moderation;
  private final SystemService system;

  public AdminService(CompetitionRepo comps, CompetitionCategoryRepo compCats,
      CategoryRepo categories, SubmissionRepo subs, CorrectionRepo cors,
      CommentRepo comments, SensitiveWordRepo words, UserRepo users,
      AuditLogRepo logs, NotificationsService notifications, ModerationService moderation,
      SystemService system) {
    this.comps = comps;
    this.compCats = compCats;
    this.categories = categories;
    this.subs = subs;
    this.cors = cors;
    this.comments = comments;
    this.words = words;
    this.users = users;
    this.logs = logs;
    this.notifications = notifications;
    this.moderation = moderation;
    this.system = system;
  }

  private void log(int adminId, String action, String targetType, int targetId, Object before, Object after) {
    AuditLog l = new AuditLog();
    l.setAdminId(adminId);
    l.setAction(action);
    l.setTargetType(targetType);
    l.setTargetId(targetId);
    l.setBefore(AppUtil.jsonString(before));
    l.setAfter(AppUtil.jsonString(after));
    l.setCreatedAt(LocalDateTime.now());
    logs.save(l);
  }

  // ═══════════ 统计 ═══════════

  public Map<String, Object> stats() {
    long compsOn = comps.findByOfflineFalse().size();
    long pendingSubs = subs.findByStatusOrderByCreatedAtDesc(SubStatus.PENDING).size();
    long pendingCors = cors.findByStatusOrderByCreatedAtDesc(CorStatus.PENDING).size();
    long pendingComments = comments
        .findByStatusInOrderByCreatedAtDesc(List.of(CommentStatus.PENDING, CommentStatus.FLAGGED)).size();
    long usersAll = users.count();
    long restricted = users.findAll().stream().filter(u -> u.getStatus() != cn.saiji.entity.UserStatus.NORMAL).count();
    long wordsAll = words.count();
    long wordsOn = words.findByEnabledTrue().size();
    long totalViews = comps.findAll().stream().mapToLong(Competition::getViews).sum();
    List<Map<String, Object>> daily = system.dailyStats(30);

    Map<String, Object> m = new LinkedHashMap<>();
    m.put("comps", compsOn);
    m.put("pendingSubs", pendingSubs);
    m.put("pendingCors", pendingCors);
    m.put("pendingComments", pendingComments);
    m.put("users", usersAll);
    m.put("restricted", restricted);
    m.put("words", wordsAll);
    m.put("enabledWords", wordsOn);
    m.put("totalViews", totalViews);
    m.put("visits30d", daily.stream().mapToLong(d -> ((Number) d.get("visits")).longValue()).sum());
    m.put("registers30d", daily.stream().mapToLong(d -> ((Number) d.get("registers")).longValue()).sum());
    m.put("daily", daily);
    return m;
  }

  // ═══════════ 审核：竞赛提交 ═══════════

  public List<Map<String, Object>> listReviewSubmissions() {
    Map<Integer, String> nick = nickById();
    List<Map<String, Object>> out = new ArrayList<>();
    for (Submission s : subs.findByStatusOrderByCreatedAtDesc(SubStatus.PENDING)) {
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("id", s.getId());
      m.put("submitter", Map.of("nickname", nick.getOrDefault(s.getSubmitterId(), "用户")));
      m.put("payload", AppUtil.json(s.getPayload()));
      m.put("dupResult", AppUtil.json(s.getDupResult()));
      m.put("status", s.getStatus().name());
      m.put("createdAt", AppUtil.dt(s.getCreatedAt()));
      out.add(m);
    }
    return out;
  }

  private Map<Integer, String> nickById() {
    Map<Integer, String> m = new HashMap<>();
    for (User u : users.findAll()) m.put(u.getId(), u.getNickname());
    return m;
  }

  public List<Map<String, Object>> listDoneSubmissions() {
    Map<Integer, String> nick = nickById();
    List<Map<String, Object>> out = new ArrayList<>();
    for (Submission s : subs.findByStatusNotOrderByCreatedAtDesc(SubStatus.PENDING)) {
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("id", s.getId());
      m.put("submitter", Map.of("nickname", nick.getOrDefault(s.getSubmitterId(), "用户")));
      m.put("payload", AppUtil.json(s.getPayload()));
      m.put("status", s.getStatus().name());
      m.put("rejectReason", s.getRejectReason());
      m.put("createdAt", AppUtil.dt(s.getCreatedAt()));
      out.add(m);
    }
    return out.size() > 20 ? out.subList(0, 20) : out;
  }

  @Transactional
  public Map<String, Object> reviewSubmission(int id, int adminId, Map<String, Object> dto) {
    Submission sub = subs.findById(id).orElse(null);
    if (sub == null || sub.getStatus() != SubStatus.PENDING) {
      throw new ApiException(HttpStatus.NOT_FOUND, "提交不存在或已处理");
    }
    JsonNode p = AppUtil.json(sub.getPayload());
    String name = p.path("name").asText();
    String label = p.hasNonNull("abbr") && !p.get("abbr").asText().isBlank() ? p.get("abbr").asText() : name;
    String action = String.valueOf(dto.get("action"));

    if ("reject".equals(action)) {
      String reason = dto.get("reason") == null ? null : String.valueOf(dto.get("reason"));
      sub.setStatus(SubStatus.REJECTED);
      sub.setRejectReason(reason);
      sub.setReviewerId(adminId);
      subs.save(sub);
      log(adminId, "驳回提交", "submission", id, null, Map.of("reason", reason));
      notifications.push(sub.getSubmitterId(), "竞赛提交未通过",
          "你提交的「" + label + "」被驳回：" + (reason == null ? "" : reason), "submission", id);
      return Map.of("status", "REJECTED");
    }

    Integer parentId = intOrNull(dto.get("parentId"));
    Integer edition = intOrNull(dto.get("edition"));
    if (parentId == null) {
      parentId = p.hasNonNull("parentId") ? p.get("parentId").asInt() : null;
    }
    if (edition == null && p.hasNonNull("edition")) {
      edition = p.get("edition").asInt();
    }

    // 分类
    List<String> catNames = new ArrayList<>();
    p.path("stages").forEach(n -> catNames.add(n.asText()));
    p.path("subjects").forEach(n -> catNames.add(n.asText()));

    // 挂载为系列新一届时，继承系列的规范名称/缩写/主办方
    String canonName = p.path("name").asText();
    String canonAbbr = p.hasNonNull("abbr") ? p.get("abbr").asText() : null;
    String canonOrganizer = p.path("organizer").asText();
    if (parentId != null) {
      Competition root = comps.findById(parentId).orElseThrow(
          () -> new ApiException(HttpStatus.BAD_REQUEST, "所属系列不存在"));
      canonName = root.getName();
      canonAbbr = root.getAbbr();
      canonOrganizer = root.getOrganizer();
    }

    Competition c = new Competition();
    c.setName(canonName);
    c.setAbbr(canonAbbr);
    c.setEdition(edition);
    c.setParentId(parentId);
    c.setOrganizer(canonOrganizer);
    c.setUrl(p.path("url").asText());
    c.setSignupUrl(p.hasNonNull("signupUrl") ? p.get("signupUrl").asText() : null);
    c.setLevel(p.path("level").asText());
    c.setEnrollStart(dateOrNull(p, "enrollStart"));
    c.setEnrollEnd(dateOrNull(p, "enrollEnd"));
    c.setCompStart(dateOrNull(p, "compStart"));
    c.setCompEnd(dateOrNull(p, "compEnd"));
    c.setFee(p.hasNonNull("fee") ? p.get("fee").asInt() : 0);
    c.setTarget(p.hasNonNull("target") ? p.get("target").asText() : null);
    c.setContent(p.path("content").asText());
    c.setAwards(p.hasNonNull("awards") ? p.get("awards").asText() : null);
    c.setSource(cn.saiji.entity.CompSource.USER);
    c.setSubmitterId(sub.getSubmitterId());
    c = comps.save(c);
    for (Category cat : categories.findByNameIn(catNames)) {
      CompetitionCategory cc = new CompetitionCategory();
      cc.setCompetitionId(c.getId());
      cc.setCategoryId(cat.getId());
      compCats.save(cc);
    }

    sub.setStatus(SubStatus.APPROVED);
    sub.setReviewerId(adminId);
    subs.save(sub);
    log(adminId, "通过提交", "submission", id, null, Map.of("competitionId", c.getId()));
    notifications.push(sub.getSubmitterId(), "竞赛提交已通过",
        "你提交的「" + label + "」已审核通过并发布！", "competition", c.getId());

    Map<String, Object> resp = new LinkedHashMap<>();
    resp.put("status", "APPROVED");
    resp.put("competitionId", c.getId());
    return resp;
  }

  private Integer intOrNull(Object o) {
    return o == null ? null : (o instanceof Number n ? n.intValue() : Integer.parseInt(String.valueOf(o)));
  }

  private LocalDateTime dateOrNull(JsonNode p, String field) {
    JsonNode n = p.get(field);
    return n == null || n.isNull() || n.asText().isBlank() ? null : LocalDate.parse(n.asText()).atStartOfDay();
  }

  // ═══════════ 审核：评论 ═══════════

  public List<Map<String, Object>> listReviewComments() {
    Map<Integer, Competition> compById = comps.findAll().stream()
        .collect(Collectors.toMap(Competition::getId, c -> c));
    Map<Integer, String> nick = nickById();
    List<Map<String, Object>> out = new ArrayList<>();
    for (Comment c : comments.findByStatusInOrderByCreatedAtDesc(List.of(CommentStatus.PENDING, CommentStatus.FLAGGED))) {
      Map<String, Object> m = new LinkedHashMap<>();
      Competition comp = compById.get(c.getCompetitionId());
      m.put("id", c.getId());
      m.put("competition", comp == null ? null : Map.of(
          "id", comp.getId(), "name", comp.getName(),
          "abbr", comp.getAbbr() == null ? "" : comp.getAbbr()));
      m.put("user", Map.of("nickname", nick.getOrDefault(c.getUserId(), "用户")));
      m.put("content", c.getContent());
      m.put("status", c.getStatus().name());
      m.put("blockedReason", c.getBlockedReason());
      m.put("reports", c.getReports());
      m.put("createdAt", AppUtil.dt(c.getCreatedAt()));
      out.add(m);
    }
    return out;
  }

  @Transactional
  public Map<String, Object> reviewComment(int id, int adminId, String action) {
    Comment c = comments.findById(id).orElse(null);
    if (c == null || !(c.getStatus() == CommentStatus.PENDING || c.getStatus() == CommentStatus.FLAGGED)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "评论不存在或不在复核队列");
    }
    c.setStatus("approve".equals(action) ? CommentStatus.APPROVED : CommentStatus.BLOCKED);
    if ("approve".equals(action)) c.setBlockedReason(null);
    comments.save(c);
    return Map.of("status", c.getStatus().name());
  }

  // ═══════════ 系列 ═══════════

  public List<Map<String, Object>> listSeriesOptions() {
    return comps.findByOfflineFalse().stream()
        .sorted(java.util.Comparator.comparing(Competition::getName))
        .limit(200)
        .map(c -> {
          Map<String, Object> m = new LinkedHashMap<>();
          m.put("id", c.getId());
          m.put("name", c.getName());
          m.put("abbr", c.getAbbr());
          m.put("edition", c.getEdition());
          return m;
        }).toList();
  }

  // ═══════════ 敏感词 ═══════════

  public List<SensitiveWord> listWords() {
    return words.findAll().stream()
        .sorted((a, b) -> Long.compare(b.getId(), a.getId())).toList();
  }

  public SensitiveWord createWord(int adminId, Map<String, String> dto) {
    if (words.findByWord(dto.get("word")).isPresent()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "该敏感词已存在");
    }
    SensitiveWord w = new SensitiveWord();
    w.setWord(dto.get("word"));
    w.setCategory(dto.get("category"));
    w.setLevel(cn.saiji.entity.WordLevel.valueOf(dto.get("level")));
    w.setEnabled(true);
    w = words.save(w);
    moderation.invalidate();
    log(adminId, "新增敏感词", "sensitiveWord", w.getId(), null, dto);
    return w;
  }

  public Map<String, Object> toggleWord(int adminId, int id, boolean enabled) {
    SensitiveWord w = words.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "敏感词不存在"));
    w.setEnabled(enabled);
    words.save(w);
    moderation.invalidate();
    log(adminId, enabled ? "启用敏感词" : "停用敏感词", "sensitiveWord", id,
        Map.of("enabled", !enabled), Map.of("enabled", enabled));
    return Map.of("ok", true);
  }

  public Map<String, Object> deleteWord(int adminId, int id) {
    words.deleteById(id);
    moderation.invalidate();
    log(adminId, "删除敏感词", "sensitiveWord", id, null, null);
    return Map.of("ok", true);
  }

  public Map<String, Object> testWord(String text) {
    ModerationService.Result r = moderation.moderate(text, -1, true);
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("decision", r.decision());
    m.put("masked", r.masked());
    m.put("audit", r.audit());
    m.put("hits", r.hits().stream().map(h -> Map.of("w", h.w(), "lv", h.lv(), "cat", h.cat())).toList());
    return m;
  }

  // ═══════════ 分类 ═══════════

  public List<Category> listCategories() {
    return categories.findAll().stream()
        .sorted(java.util.Comparator.comparing(Category::getType).thenComparing(Category::getSort)).toList();
  }

  public Category createCategory(int adminId, Map<String, Object> dto) {
    CatType type = CatType.valueOf(String.valueOf(dto.get("type")));
    String name = String.valueOf(dto.get("name"));
    if (!categories.findByTypeAndName(type, name).isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "该分类已存在");
    }
    Category c = new Category();
    c.setType(type);
    c.setName(name);
    c.setSort(dto.get("sort") instanceof Number n ? n.intValue() : 0);
    c.setVisible(true);
    c = categories.save(c);
    log(adminId, "新增分类", "category", c.getId(), null, dto);
    return c;
  }

  public Category updateCategory(int adminId, int id, Map<String, Object> dto) {
    Category c = categories.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "分类不存在"));
    if (dto.containsKey("name")) {
      String name = String.valueOf(dto.get("name"));
      if (!name.equals(c.getName())
          && !categories.findByTypeAndName(c.getType(), name).isEmpty()) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "该分类已存在");
      }
      c.setName(name);
    }
    if (dto.get("sort") instanceof Number n) c.setSort(n.intValue());
    if (dto.get("visible") instanceof Boolean b) c.setVisible(b);
    c = categories.save(c);
    log(adminId, "编辑分类", "category", id, null, dto);
    return c;
  }

  public Map<String, Object> deleteCategory(int adminId, int id) {
    long used = compCats.findAll().stream().filter(cc -> cc.getCategoryId() == id).count();
    if (used > 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "该分类正被 " + used + " 场竞赛使用，无法删除（可改为隐藏）");
    }
    Category c = categories.findById(id).orElse(null);
    if (c == null) throw new ApiException(HttpStatus.NOT_FOUND, "分类不存在");
    categories.deleteById(id);
    log(adminId, "删除分类", "category", id, Map.of("name", c.getName()), null);
    return Map.of("ok", true);
  }

  // ═══════════ 竞赛管理 ═══════════

  public Map<String, Object> listComps(String q, int page, int pageSize) {
    List<Competition> rows = new ArrayList<>(comps.findAll());
    if (q != null && !q.isBlank()) {
      String kw = q.toLowerCase();
      rows = rows.stream().filter(c ->
          c.getName().toLowerCase().contains(kw)
              || (c.getAbbr() != null && c.getAbbr().toLowerCase().contains(kw))
              || c.getOrganizer().toLowerCase().contains(kw)).toList();
    }
    rows = rows.stream()
        .sorted(java.util.Comparator.comparing(Competition::getName)
            .thenComparing(Competition::getEdition, java.util.Comparator.nullsFirst(Integer::compareTo)))
        .toList();
    Map<Integer, List<String[]>> catMap = catNames();
    Map<Integer, String> nick = nickById();

    Map<String, Object> resp = new LinkedHashMap<>();
    resp.put("total", rows.size());
    resp.put("items", rows.stream().skip((long) (page - 1) * pageSize).limit(pageSize).map(c -> {
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("id", c.getId());
      m.put("name", c.getName());
      m.put("abbr", c.getAbbr());
      m.put("edition", c.getEdition());
      m.put("parentId", c.getParentId());
      m.put("organizer", c.getOrganizer());
      m.put("level", c.getLevel());
      m.put("url", c.getUrl());
      m.put("fee", c.getFee());
      m.put("enrollStart", AppUtil.d(c.getEnrollStart()));
      m.put("enrollEnd", AppUtil.d(c.getEnrollEnd()));
      m.put("compStart", AppUtil.d(c.getCompStart()));
      m.put("compEnd", AppUtil.d(c.getCompEnd()));
      m.put("target", c.getTarget());
      m.put("content", c.getContent());
      m.put("awards", c.getAwards());
      m.put("offline", c.getOffline());
      m.put("source", c.getSource().name());
      List<String[]> cats = catMap.getOrDefault(c.getId(), List.of());
      m.put("stages", cats.stream().filter(a -> "STAGE".equals(a[0])).map(a -> a[1]).toList());
      m.put("subjects", cats.stream().filter(a -> "SUBJECT".equals(a[0])).map(a -> a[1]).toList());
      m.put("tags", cats.stream().filter(a -> "TAG".equals(a[0])).map(a -> a[1]).toList());
      return m;
    }).toList());
    return resp;
  }

  private Map<Integer, List<String[]>> catNames() {
    Map<Integer, Category> catById = categories.findAll().stream()
        .collect(Collectors.toMap(Category::getId, c -> c));
    Map<Integer, List<String[]>> map = new HashMap<>();
    for (CompetitionCategory cc : compCats.findAll()) {
      Category c = catById.get(cc.getCategoryId());
      if (c == null) continue;
      map.computeIfAbsent(cc.getCompetitionId(), k -> new ArrayList<>())
          .add(new String[] {c.getType().name(), c.getName()});
    }
    return map;
  }

  public Map<String, Object> toggleCompOffline(int adminId, int id, boolean offline) {
    Competition c = comps.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "竞赛不存在"));
    List<Integer> ids = new ArrayList<>(List.of(id));
    for (Competition child : comps.findByParentId(id)) ids.add(child.getId());
    for (Integer i : ids) {
      Competition x = comps.findById(i).orElseThrow();
      x.setOffline(offline);
      comps.save(x);
    }
    log(adminId, offline ? "下架竞赛" : "上架竞赛", "competition", id,
        Map.of("offline", c.getOffline()), Map.of("offline", offline));
    return Map.of("ok", true, "affected", ids.size());
  }

  @Transactional
  public Map<String, Object> editComp(int adminId, int id, Map<String, Object> dto) {
    Competition c = comps.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "竞赛不存在"));
    if (dto.containsKey("tags") && dto.get("tags") instanceof List<?> rawTags) {
      List<String> names = rawTags.stream().map(String::valueOf).distinct().toList();
      for (String n : names) {
        if (categories.findByTypeAndName(CatType.TAG, n).isEmpty()) {
          Category t = new Category();
          t.setType(CatType.TAG);
          t.setName(n);
          t.setSort(99);
          t.setVisible(true);
          categories.save(t);
        }
      }
      Set<Integer> want = categories.findByTypeAndNameIn(CatType.TAG, names).stream()
          .map(Category::getId).collect(Collectors.toSet());
      List<CompetitionCategory> current = compCats.findAll().stream()
          .filter(cc -> cc.getCompetitionId() == id && catIsTag(cc.getCategoryId())).toList();
      Set<Integer> have = current.stream().map(CompetitionCategory::getCategoryId).collect(Collectors.toSet());
      for (CompetitionCategory cc : current) {
        if (!want.contains(cc.getCategoryId())) compCats.delete(cc);
      }
      for (Integer w : want) {
        if (!have.contains(w)) {
          CompetitionCategory cc = new CompetitionCategory();
          cc.setCompetitionId(id);
          cc.setCategoryId(w);
          compCats.save(cc);
        }
      }
    }
    for (Map.Entry<String, Object> e : dto.entrySet()) {
      if (e.getKey().equals("tags")) continue;
      Object v = e.getValue();
      if (v == null || "".equals(v)) continue;
      switch (e.getKey()) {
        case "name" -> c.setName(String.valueOf(v));
        case "abbr" -> c.setAbbr(String.valueOf(v));
        case "organizer" -> c.setOrganizer(String.valueOf(v));
        case "url" -> c.setUrl(String.valueOf(v));
        case "level" -> c.setLevel(String.valueOf(v));
        case "enrollStart" -> c.setEnrollStart(LocalDate.parse(String.valueOf(v)).atStartOfDay());
        case "enrollEnd" -> c.setEnrollEnd(LocalDate.parse(String.valueOf(v)).atStartOfDay());
        case "compStart" -> c.setCompStart(LocalDate.parse(String.valueOf(v)).atStartOfDay());
        case "compEnd" -> c.setCompEnd(LocalDate.parse(String.valueOf(v)).atStartOfDay());
        case "fee" -> c.setFee(((Number) v).intValue());
        case "target" -> c.setTarget(String.valueOf(v));
        case "content" -> c.setContent(String.valueOf(v));
        case "awards" -> c.setAwards(String.valueOf(v));
        default -> { }
      }
    }
    comps.save(c);
    log(adminId, "编辑竞赛", "competition", id, null, dto);
    return Map.of("id", c.getId());
  }

  private boolean catIsTag(int categoryId) {
    return categories.findById(categoryId).map(x -> x.getType() == CatType.TAG).orElse(false);
  }

  // ═══════════ 用户管理 ═══════════

  public Map<String, Object> listUsers(String q, int page, int pageSize) {
    List<User> rows = new ArrayList<>(users.findAll());
    if (q != null && !q.isBlank()) {
      String kw = q.toLowerCase();
      rows = rows.stream().filter(u ->
          u.getNickname().toLowerCase().contains(kw)
              || u.getEmail().toLowerCase().contains(kw)
              || u.getPhone().contains(kw)).toList();
    }
    rows = rows.stream()
        .sorted(java.util.Comparator.comparing(User::getCreatedAt).reversed()).toList();
    Map<String, Object> resp = new LinkedHashMap<>();
    resp.put("total", rows.size());
    resp.put("items", rows.stream().skip((long) (page - 1) * pageSize).limit(pageSize).map(u -> {
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("id", u.getId());
      m.put("nickname", u.getNickname());
      m.put("phone", u.getPhone().substring(0, 3) + "****" + u.getPhone().substring(7));
      m.put("email", u.getEmail());
      m.put("role", u.getRole().name());
      m.put("status", u.getStatus().name());
      m.put("creditScore", u.getCreditScore());
      m.put("createdAt", AppUtil.d(u.getCreatedAt()));
      return m;
    }).toList());
    return resp;
  }

  public Map<String, Object> setUserStatus(int adminId, int id, String status) {
    if (id == adminId) throw new ApiException(HttpStatus.BAD_REQUEST, "不能操作自己的账号");
    User u = users.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "用户不存在"));
    if (u.getRole() == cn.saiji.entity.UserRole.ADMIN) {
      throw new ApiException(HttpStatus.FORBIDDEN, "不能操作管理员账号");
    }
    cn.saiji.entity.UserStatus st = cn.saiji.entity.UserStatus.valueOf(status);
    u.setStatus(st);
    users.save(u);
    log(adminId, "用户状态变更", "user", id, null, Map.of("status", status));
    return Map.of("id", u.getId(), "status", u.getStatus().name());
  }

  // ═══════════ 操作日志 ═══════════

  public Map<String, Object> listLogs(int page, int pageSize) {
    long total = logs.count();
    List<AuditLog> rows = logs.findAll(PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.DESC, "createdAt")))
        .getContent();
    Map<Integer, String> nick = nickById();
    Map<String, Object> resp = new LinkedHashMap<>();
    resp.put("total", total);
    resp.put("items", rows.stream().map(l -> {
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("id", l.getId());
      m.put("admin", nick.getOrDefault(l.getAdminId(), "#" + l.getAdminId()));
      m.put("action", l.getAction());
      m.put("targetType", l.getTargetType());
      m.put("targetId", l.getTargetId());
      m.put("before", AppUtil.json(l.getBefore()));
      m.put("after", AppUtil.json(l.getAfter()));
      m.put("createdAt", l.getCreatedAt().toString().replace('T', ' ').substring(0, 19));
      return m;
    }).toList());
    return resp;
  }

  // ═══════════ 竞赛信息更新机制 ═══════════

  /** 官网巡检：并发检查在架竞赛官网可达性，返回死链清单 */
  public Map<String, Object> linkCheck(int adminId) {
    List<Competition> all = comps.findByOfflineFalse();
    HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL)
        .connectTimeout(Duration.ofSeconds(8)).build();
    record Item(int id, String name, String url) {}
    List<Map<String, Object>> results = new ArrayList<>();
    int batch = 10;
    for (int i = 0; i < all.size(); i += batch) {
      List<Competition> chunk = all.subList(i, Math.min(i + batch, all.size()));
      chunk.parallelStream().forEach(c -> {
        Object status;
        boolean ok = false;
        try {
          HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(c.getUrl())).timeout(Duration.ofSeconds(8));
          HttpRequest head = b.method("HEAD", HttpRequest.BodyPublishers.noBody()).build();
          HttpResponse<Void> res = client.send(head, HttpResponse.BodyHandlers.discarding());
          int code = res.statusCode();
          if (code >= 400) {
            HttpRequest get = HttpRequest.newBuilder(URI.create(c.getUrl())).timeout(Duration.ofSeconds(8))
                .GET().build();
            code = client.send(get, HttpResponse.BodyHandlers.discarding()).statusCode();
          }
          ok = code < 400;
          status = code;
        } catch (Exception e) {
          status = e.getMessage() != null && e.getMessage().contains("timed out") ? "超时" : "不可达";
        }
        synchronized (results) {
          Map<String, Object> m = new LinkedHashMap<>();
          m.put("id", c.getId());
          m.put("name", c.getName());
          m.put("url", c.getUrl());
          m.put("ok", ok);
          m.put("status", status);
          results.add(m);
        }
      });
    }
    List<Map<String, Object>> dead = results.stream().filter(r -> !(boolean) r.get("ok")).toList();
    log(adminId, "官网巡检", "competition", 0, null,
        Map.of("total", results.size(), "dead", dead.size()));
    Map<String, Object> resp = new LinkedHashMap<>();
    resp.put("checked", results.size());
    resp.put("ok", results.size() - dead.size());
    resp.put("dead", dead);
    resp.put("checkedAt", LocalDateTime.now().toString().replace('T', ' ').substring(0, 19));
    return resp;
  }

  /** 批量导入/更新：按名称 upsert */
  @Transactional
  public Map<String, Object> importComps(int adminId, JsonNode items) {
    if (items == null || !items.isArray() || items.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "导入内容为空");
    }
    if (items.size() > 500) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "单次最多导入 500 条");
    }
    int created = 0;
    int updated = 0;
    List<String> skipped = new ArrayList<>();
    Set<String> skipKeys = Set.of("name", "tags", "stages", "subjects", "edition", "parentId");
    Set<String> dateKeys = Set.of("enrollStart", "enrollEnd", "compStart", "compEnd");
    for (JsonNode it : items) {
      String name = it.path("name").asText(null);
      if (name == null || name.isBlank()) {
        skipped.add("(缺 name)");
        continue;
      }
      Competition existing = comps.findAll().stream()
          .filter(c -> name.equals(c.getName()) && c.getParentId() == null).findFirst().orElse(null);
      if (existing == null && (it.path("url").asText("").isBlank())) {
        skipped.add(name + "（新竞赛缺 url）");
        continue;
      }
      if (existing != null) {
        applyImportFields(existing, it, skipKeys, dateKeys);
        comps.save(existing);
        updated++;
      } else {
        Competition c = new Competition();
        c.setName(name);
        c.setUrl(it.path("url").asText());
        c.setOrganizer(it.path("organizer").asText("未知主办方"));
        c.setLevel(it.path("level").asText("国家级"));
        c.setContent(it.path("content").asText("（批量导入，简介待补充）"));
        applyImportFields(c, it, skipKeys, dateKeys);
        if (c.getContent() == null) c.setContent("（批量导入，简介待补充）");
        comps.save(c);
        created++;
      }
    }
    log(adminId, "批量导入竞赛", "competition", 0, null,
        Map.of("created", created, "updated", updated, "skipped", skipped.size()));
    return Map.of("created", created, "updated", updated, "skipped", skipped);
  }

  private void applyImportFields(Competition c, JsonNode it, Set<String> skipKeys, Set<String> dateKeys) {
    it.fields().forEachRemaining(f -> {
      String k = f.getKey();
      JsonNode v = f.getValue();
      if (skipKeys.contains(k) || v.isNull() || (v.isTextual() && v.asText().isEmpty())) return;
      switch (k) {
        case "name", "url", "stages", "subjects", "tags", "edition", "parentId" -> { }
        case "abbr" -> c.setAbbr(v.asText());
        case "organizer" -> c.setOrganizer(v.asText());
        case "level" -> c.setLevel(v.asText());
        case "signupUrl" -> c.setSignupUrl(v.asText());
        case "fee" -> c.setFee(v.asInt());
        case "target" -> c.setTarget(v.asText());
        case "content" -> c.setContent(v.asText());
        case "awards" -> c.setAwards(v.asText());
        case "enrollStart" -> c.setEnrollStart(v.asText().isBlank() ? null : LocalDate.parse(v.asText()).atStartOfDay());
        case "enrollEnd" -> c.setEnrollEnd(v.asText().isBlank() ? null : LocalDate.parse(v.asText()).atStartOfDay());
        case "compStart" -> c.setCompStart(v.asText().isBlank() ? null : LocalDate.parse(v.asText()).atStartOfDay());
        case "compEnd" -> c.setCompEnd(v.asText().isBlank() ? null : LocalDate.parse(v.asText()).atStartOfDay());
        default -> { }
      }
    });
  }
}
