package cn.saiji.service;

import cn.saiji.config.GlobalExceptionHandler.ApiException;
import cn.saiji.entity.CatType;
import cn.saiji.entity.Category;
import cn.saiji.entity.Comment;
import cn.saiji.entity.CommentStatus;
import cn.saiji.entity.Competition;
import cn.saiji.entity.CompetitionCategory;
import cn.saiji.entity.CompetitionVersion;
import cn.saiji.repo.CategoryRepo;
import cn.saiji.repo.CommentRepo;
import cn.saiji.repo.CompetitionCategoryRepo;
import cn.saiji.repo.CompetitionRepo;
import cn.saiji.repo.CompetitionVersionRepo;
import cn.saiji.util.AppUtil;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class CompetitionsService {

  private static final long DAY = 24 * 60 * 60 * 1000L;

  private final CompetitionRepo comps;
  private final CompetitionCategoryRepo compCats;
  private final CompetitionVersionRepo versions;
  private final CommentRepo comments;
  private final CategoryRepo categories;
  private final SystemService system;
  private final cn.saiji.repo.UserRepo users;

  public CompetitionsService(CompetitionRepo comps, CompetitionCategoryRepo compCats,
      CompetitionVersionRepo versions, CommentRepo comments, CategoryRepo categories,
      SystemService system, cn.saiji.repo.UserRepo users) {
    this.comps = comps;
    this.compCats = compCats;
    this.versions = versions;
    this.comments = comments;
    this.categories = categories;
    this.system = system;
    this.users = users;
  }

  private static Object orZero(Object o) {
    return o == null ? 0 : o;
  }

  public static String statusOf(Competition c) {
    if (Boolean.TRUE.equals(c.getOffline())) return "已下架";
    String t = LocalDate.now().toString();
    if (c.getEnrollStart() != null && c.getEnrollStart().toLocalDate().toString().compareTo(t) > 0) return "未开始报名";
    if (c.getEnrollEnd() != null && c.getEnrollEnd().toLocalDate().toString().compareTo(t) >= 0) return "报名中";
    if (c.getCompEnd() != null && c.getCompEnd().toLocalDate().toString().compareTo(t) < 0) return "已结束";
    return "进行中";
  }

  private static int editionWeight(Competition c) {
    return c.getEdition() != null ? c.getEdition()
        : (c.getCompStart() != null ? c.getCompStart().getYear() : 0);
  }

  /** 系列分组：同竞赛不同届合并展示，列表只显示最新一届代表 */
  private List<Competition> groupReps(List<Competition> rows, Map<Integer, Integer> groupSizeOut) {
    Map<Integer, Competition> byId = rows.stream().collect(Collectors.toMap(Competition::getId, c -> c));
    Map<Integer, List<Competition>> groups = new LinkedHashMap<>();
    for (Competition r : rows) {
      Competition cur = r;
      Set<Integer> seen = new java.util.HashSet<>();
      while (cur.getParentId() != null && byId.containsKey(cur.getParentId()) && !seen.contains(cur.getId())) {
        seen.add(cur.getId());
        cur = byId.get(cur.getParentId());
      }
      groups.computeIfAbsent(cur.getId(), k -> new ArrayList<>()).add(r);
    }
    List<Competition> reps = new ArrayList<>();
    for (List<Competition> members : groups.values()) {
      reps.add(members.stream()
          .max(Comparator.comparingInt(CompetitionsService::editionWeight).thenComparing(Competition::getId))
          .orElseThrow());
      groupSizeOut.put(reps.get(reps.size() - 1).getId(), members.size());
    }
    return reps;
  }

  private Integer rootIdOf(Competition c, Map<Integer, Competition> byId) {
    Competition cur = c;
    Set<Integer> seen = new java.util.HashSet<>();
    while (cur.getParentId() != null && byId.containsKey(cur.getParentId()) && !seen.contains(cur.getId())) {
      seen.add(cur.getId());
      cur = byId.get(cur.getParentId());
    }
    return cur.getId();
  }

  public Map<String, Object> list(Map<String, String> q) {
    List<Competition> rows = comps.findByOfflineFalse();
    Map<Integer, List<String[]>> catMap = loadCatNames();

    if (q.get("q") != null && !q.get("q").isBlank()) {
      String kw = q.get("q").toLowerCase();
      rows = rows.stream().filter(c ->
          c.getName().toLowerCase().contains(kw)
              || (c.getAbbr() != null && c.getAbbr().toLowerCase().contains(kw))
              || c.getOrganizer().toLowerCase().contains(kw)).toList();
    }
    if (q.get("level") != null && !q.get("level").isBlank()) {
      rows = rows.stream().filter(c -> q.get("level").equals(c.getLevel())).toList();
    }
    if (q.get("enrollEndAfter") != null && !q.get("enrollEndAfter").isBlank()
        || q.get("enrollEndBefore") != null && !q.get("enrollEndBefore").isBlank()) {
      String after = orMin(q.get("enrollEndAfter"));
      String before = orMax(q.get("enrollEndBefore"));
      rows = rows.stream().filter(c -> {
        if (c.getEnrollEnd() == null) return false;
        String d = c.getEnrollEnd().toLocalDate().toString();
        return d.compareTo(after) >= 0 && d.compareTo(before) <= 0;
      }).toList();
    }
    if (q.get("stage") != null && !q.get("stage").isBlank()) {
      rows = filterByCat(rows, catMap, CatType.STAGE, q.get("stage"));
    }
    if (q.get("subject") != null && !q.get("subject").isBlank()) {
      rows = filterByCat(rows, catMap, CatType.SUBJECT, q.get("subject"));
    }
    if (q.get("tag") != null && !q.get("tag").isBlank()) {
      rows = filterByCat(rows, catMap, CatType.TAG, q.get("tag"));
    }

    Map<Integer, Integer> groupSize = new HashMap<>();
    List<Competition> reps = groupReps(new ArrayList<>(rows), groupSize);
    reps.sort(java.util.Comparator.comparing(Competition::getCreatedAt,
        java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())));

    List<Map<String, Object>> items = new ArrayList<>();
    for (Competition c : reps) {
      Map<String, Object> d = decorate(c, catMap, false);
      d.put("seriesCount", groupSize.getOrDefault(c.getId(), 1));
      items.add(d);
    }
    if (q.get("status") != null && !q.get("status").isBlank()) {
      items = items.stream().filter(i -> q.get("status").equals(i.get("status"))).collect(Collectors.toList());
    }

    int page = parseInt(q.get("page"), 1);
    int pageSize = parseInt(q.get("pageSize"), 12);
    Map<String, Object> resp = new LinkedHashMap<>();
    resp.put("total", items.size());
    resp.put("page", page);
    resp.put("pageSize", pageSize);
    resp.put("items", items.stream().skip((long) (page - 1) * pageSize).limit(pageSize).toList());
    return resp;
  }

  private String orMin(String d) {
    return d == null || d.isBlank() ? "0000-01-01" : d;
  }

  private String orMax(String d) {
    return d == null || d.isBlank() ? "9999-12-31" : d;
  }

  private int parseInt(String s, int def) {
    try {
      return Integer.parseInt(s);
    } catch (Exception e) {
      return def;
    }
  }

  private List<Competition> filterByCat(List<Competition> rows, Map<Integer, List<String[]>> catMap,
      CatType type, String name) {
    Set<Integer> ids = catMap.entrySet().stream()
        .filter(e -> e.getValue().stream().anyMatch(a -> a[0].equals(type.name()) && a[1].equals(name)))
        .map(Map.Entry::getKey).collect(Collectors.toSet());
    return rows.stream().filter(c -> ids.contains(c.getId())).toList();
  }

  /** competitionId -> [ [type, name] ] */
  public Map<Integer, List<String[]>> loadCatNames() {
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

  public Map<String, Object> detail(int id) {
    Competition c = comps.findById(id).orElse(null);
    if (c == null || Boolean.TRUE.equals(c.getOffline())) {
      throw new ApiException(HttpStatus.NOT_FOUND, "竞赛不存在或已下架");
    }
    c.setViews(c.getViews() + 1);
    comps.save(c);
    system.bumpStat("visits");

    // 同系列历届（含自身），按届次倒序
    List<Competition> siblings = comps.findByOfflineFalse();
    Map<Integer, Competition> byId = siblings.stream()
        .collect(Collectors.toMap(Competition::getId, s -> s));
    int rootId = rootIdOf(c, byId);
    List<Map<String, Object>> editions = new ArrayList<>();
    for (Competition s : siblings) {
      if (rootIdOf(s, byId) == rootId) {
        Map<String, Object> e = new LinkedHashMap<>();
        e.put("id", s.getId());
        e.put("edition", s.getEdition() != null ? s.getEdition()
            : (s.getCompStart() != null ? s.getCompStart().getYear() : null));
        e.put("current", s.getId() == c.getId());
        e.put("status", statusOf(s));
        editions.add(e);
      }
    }
    editions.sort((a, b) -> Integer.compare(
        ((Number) orZero(b.get("edition"))).intValue(),
        ((Number) orZero(a.get("edition"))).intValue()));

    Map<Integer, List<String[]>> catMap = loadCatNames();
    Map<String, Object> d = decorate(c, catMap, true);
    d.put("edition", c.getEdition() != null ? c.getEdition()
        : (c.getCompStart() != null ? c.getCompStart().getYear() : null));
    d.put("editions", editions);
    return d;
  }

  public Map<String, Object> create(Map<String, Object> dto) {
    Competition c = new Competition();
    c.setName(str(dto.get("name")));
    c.setAbbr(str(dto.get("abbr")));
    c.setEdition(intOrNull(dto.get("edition")));
    c.setParentId(intOrNull(dto.get("parentId")));
    c.setOrganizer(str(dto.get("organizer")));
    c.setUrl(str(dto.get("url")));
    c.setSignupUrl(str(dto.get("signupUrl")));
    c.setLevel(str(dto.get("level")));
    c.setEnrollStart(dateOrNull(dto.get("enrollStart")));
    c.setEnrollEnd(dateOrNull(dto.get("enrollEnd")));
    c.setCompStart(dateOrNull(dto.get("compStart")));
    c.setCompEnd(dateOrNull(dto.get("compEnd")));
    c.setFee(intOr(dto.get("fee"), 0));
    c.setTarget(str(dto.get("target")));
    c.setContent(str(dto.get("content")));
    c.setAwards(str(dto.get("awards")));
    c = comps.save(c);
    linkCategories(c.getId(), names(dto.get("stages")), names(dto.get("subjects")), names(dto.get("tags")));
    Map<String, Object> resp = new LinkedHashMap<>();
    resp.put("id", c.getId());
    return resp;
  }

  public void linkCategories(int compId, List<String> stages, List<String> subjects, List<String> tags) {
    List<String> all = new ArrayList<>();
    if (stages != null) all.addAll(stages);
    if (subjects != null) all.addAll(subjects);
    if (tags != null) all.addAll(tags);
    if (all.isEmpty()) return;
    for (Category cat : categories.findByNameIn(all)) {
      CompetitionCategory cc = new CompetitionCategory();
      cc.setCompetitionId(compId);
      cc.setCategoryId(cat.getId());
      compCats.save(cc);
    }
  }

  @SuppressWarnings("unchecked")
  private List<String> names(Object o) {
    return o instanceof List<?> l ? (List<String>) l : null;
  }

  private String str(Object o) {
    return o == null ? null : String.valueOf(o);
  }

  private Integer intOrNull(Object o) {
    return o == null ? null : (o instanceof Number n ? n.intValue() : Integer.parseInt(String.valueOf(o)));
  }

  private int intOr(Object o, int def) {
    try {
      return intOrNull(o) == null ? def : intOrNull(o);
    } catch (Exception e) {
      return def;
    }
  }

  private LocalDateTime dateOrNull(Object o) {
    String s = str(o);
    return s == null || s.isBlank() ? null : LocalDate.parse(s).atStartOfDay();
  }

  private Map<String, Object> decorate(Competition c, Map<Integer, List<String[]>> catMap, boolean withDetail) {
    List<String[]> cats = catMap.getOrDefault(c.getId(), List.of());
    List<String> stages = cats.stream().filter(a -> "STAGE".equals(a[0])).map(a -> a[1]).toList();
    List<String> subjects = cats.stream().filter(a -> "SUBJECT".equals(a[0])).map(a -> a[1]).toList();
    List<String> tags = cats.stream().filter(a -> "TAG".equals(a[0])).map(a -> a[1]).toList();

    Map<String, Object> m = new LinkedHashMap<>();
    m.put("id", c.getId());
    m.put("name", c.getName());
    m.put("abbr", c.getAbbr());
    m.put("edition", c.getEdition());
    m.put("organizer", c.getOrganizer());
    m.put("url", c.getUrl());
    m.put("signupUrl", c.getSignupUrl());
    m.put("level", c.getLevel());
    m.put("enrollStart", AppUtil.d(c.getEnrollStart()));
    m.put("enrollEnd", AppUtil.d(c.getEnrollEnd()));
    m.put("compStart", AppUtil.d(c.getCompStart()));
    m.put("compEnd", AppUtil.d(c.getCompEnd()));
    m.put("fee", c.getFee());
    m.put("target", c.getTarget());
    m.put("content", c.getContent());
    m.put("awards", c.getAwards());
    m.put("source", c.getSource().name());
    m.put("views", c.getViews());
    m.put("stages", stages);
    m.put("subjects", subjects);
    m.put("tags", tags);
    m.put("status", statusOf(c));
    m.put("daysLeft", c.getEnrollEnd() == null ? null
        : (int) Math.ceil(java.time.Duration.between(LocalDateTime.now(), c.getEnrollEnd()).toMillis() / (double) DAY));
    if (withDetail) {
      Map<Integer, String> nickById = new HashMap<>();
      for (cn.saiji.entity.User u : users.findAll()) {
        nickById.put(u.getId(), u.getNickname());
      }
      List<Map<String, Object>> cms = new ArrayList<>();
      for (Comment cm : comments.findByCompetitionIdAndStatusOrderByCreatedAtDesc(c.getId(), CommentStatus.APPROVED)) {
        Map<String, Object> x = new LinkedHashMap<>();
        x.put("id", cm.getId());
        x.put("nickname", nickById.getOrDefault(cm.getUserId(), "用户"));
        x.put("content", cm.getFilteredContent() != null ? cm.getFilteredContent() : cm.getContent());
        x.put("masked", cm.getFilteredContent() != null);
        x.put("createdAt", AppUtil.d(cm.getCreatedAt()));
        cms.add(x);
      }
      m.put("comments", cms);
      List<Map<String, Object>> vs = new ArrayList<>();
      for (CompetitionVersion v : versions.findTop10ByCompetitionIdOrderByCreatedAtDesc(c.getId())) {
        Map<String, Object> x = new LinkedHashMap<>();
        x.put("field", v.getField());
        x.put("oldValue", v.getOldValue());
        x.put("newValue", v.getNewValue());
        x.put("createdAt", AppUtil.d(v.getCreatedAt()));
        vs.add(x);
      }
      m.put("versions", vs);
    }
    return m;
  }
}
