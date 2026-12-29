package cn.saiji.service;

import cn.saiji.config.GlobalExceptionHandler.ApiException;
import cn.saiji.entity.Competition;
import cn.saiji.entity.Submission;
import cn.saiji.entity.SubStatus;
import cn.saiji.repo.CompetitionRepo;
import cn.saiji.repo.SubmissionRepo;
import cn.saiji.repo.UserRepo;
import cn.saiji.util.AppUtil;
import com.fasterxml.jackson.databind.JsonNode;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** 查重引擎：URL 规范化精确比对 + 名称二元组相似度 + 缩写命中 */
@Service
public class SubmissionsService {

  private final SubmissionRepo subs;
  private final CompetitionRepo comps;

  public SubmissionsService(SubmissionRepo subs, CompetitionRepo comps) {
    this.subs = subs;
    this.comps = comps;
  }

  static String normalizeUrl(String u) {
    try {
      URI x = URI.create(u.trim());
      String host = x.getHost() == null ? "" : x.getHost().toLowerCase();
      if (host.startsWith("www.")) host = host.substring(4);
      String path = x.getPath() == null ? "" : x.getPath().replaceAll("/+$", "");
      return host + path;
    } catch (Exception e) {
      return u.trim().toLowerCase();
    }
  }

  static Set<String> grams(String s) {
    String t = s.replaceAll("[\\s·,，。()（）''“”\"]", "");
    Set<String> r = new HashSet<>();
    for (int i = 0; i < t.length() - 1; i++) r.add(t.substring(i, i + 2));
    return r;
  }

  static double similarity(String a, String b) {
    Set<String> A = grams(a);
    Set<String> B = grams(b);
    if (A.isEmpty() || B.isEmpty()) return 0;
    long n = A.stream().filter(B::contains).count();
    return (double) n / Math.min(A.size(), B.size());
  }

  public List<Map<String, Object>> dupCheck(Map<String, Object> dto) {
    String name = str(dto.get("name"));
    String abbr = str(dto.get("abbr"));
    String url = str(dto.get("url"));
    List<Map<String, Object>> res = new ArrayList<>();
    for (Competition c : comps.findByOfflineFalse()) {
      List<String> why = new ArrayList<>();
      if (url != null && !url.isBlank() && normalizeUrl(url).equals(normalizeUrl(c.getUrl()))) {
        why.add("官网链接一致");
      }
      if (abbr != null && !abbr.isBlank() && c.getAbbr() != null
          && abbr.equalsIgnoreCase(c.getAbbr())) {
        why.add("缩写一致");
      }
      if (name != null) {
        double s = similarity(name, c.getName());
        if (s >= 0.45) why.add("名称相似度 " + Math.round(s * 100) + "%");
      }
      if (!why.isEmpty()) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("name", c.getName());
        m.put("abbr", c.getAbbr());
        m.put("edition", c.getEdition());
        m.put("why", why);
        res.add(m);
      }
    }
    res.sort(Comparator.comparingInt((Map<String, Object> m) -> ((List<?>) m.get("why")).size()).reversed());
    return res.size() > 8 ? res.subList(0, 8) : res;
  }

  private String str(Object o) {
    return o == null ? null : String.valueOf(o);
  }

  public Map<String, Object> create(int userId, Map<String, Object> dto) {
    List<?> stages = (List<?>) dto.get("stages");
    List<?> subjects = (List<?>) dto.get("subjects");
    if (stages == null || stages.isEmpty() || subjects == null || subjects.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "请选择面向学段与学科类别");
    }
    List<Map<String, Object>> dupResult = dupCheck(dto);
    Submission s = new Submission();
    s.setSubmitterId(userId);
    s.setPayload(AppUtil.jsonString(dto));
    s.setDupResult(AppUtil.jsonString(dupResult));
    s.setStatus(SubStatus.PENDING);
    s.setCreatedAt(LocalDateTime.now());
    s = subs.save(s);
    Map<String, Object> resp = new LinkedHashMap<>();
    resp.put("id", s.getId());
    resp.put("dupResult", dupResult);
    resp.put("status", s.getStatus().name());
    return resp;
  }

  public List<Map<String, Object>> mine(int userId) {
    List<Submission> rows = subs.findTop20BySubmitterIdOrderByCreatedAtDesc(userId);
    List<Map<String, Object>> out = new ArrayList<>();
    for (Submission s : rows) {
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("id", s.getId());
      m.put("status", s.getStatus().name());
      m.put("rejectReason", s.getRejectReason());
      m.put("createdAt", AppUtil.d(s.getCreatedAt()));
      m.put("payload", AppUtil.json(s.getPayload()));
      out.add(m);
    }
    return out;
  }
}
