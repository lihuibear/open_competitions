package cn.saiji.service;

import cn.saiji.config.GlobalExceptionHandler.ApiException;
import cn.saiji.entity.Correction;
import cn.saiji.entity.CorStatus;
import cn.saiji.entity.Competition;
import cn.saiji.repo.AuditLogRepo;
import cn.saiji.repo.CompetitionRepo;
import cn.saiji.repo.CompetitionVersionRepo;
import cn.saiji.repo.CorrectionRepo;
import cn.saiji.repo.UserRepo;
import cn.saiji.util.AppUtil;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CorrectionsService {

  public static final Map<String, String> EDITABLE_FIELDS = Map.ofEntries(
      Map.entry("name", "竞赛名称"), Map.entry("organizer", "主办方"),
      Map.entry("url", "官网链接"), Map.entry("signupUrl", "报名链接"),
      Map.entry("enrollStart", "报名开始时间"), Map.entry("enrollEnd", "报名截止时间"),
      Map.entry("compStart", "比赛开始时间"), Map.entry("compEnd", "比赛结束时间"),
      Map.entry("fee", "参赛费用(元)"), Map.entry("target", "参赛对象"));

  private final CorrectionRepo cors;
  private final CompetitionRepo comps;
  private final CompetitionVersionRepo versions;
  private final AuditLogRepo logs;
  private final UserRepo users;
  private final NotificationsService notifications;

  public CorrectionsService(CorrectionRepo cors, CompetitionRepo comps,
      CompetitionVersionRepo versions, AuditLogRepo logs, UserRepo users,
      NotificationsService notifications) {
    this.cors = cors;
    this.comps = comps;
    this.versions = versions;
    this.logs = logs;
    this.users = users;
    this.notifications = notifications;
  }

  public Map<String, Object> create(int competitionId, int userId, Map<String, String> dto) {
    Competition comp = comps.findById(competitionId).orElse(null);
    if (comp == null || Boolean.TRUE.equals(comp.getOffline())) {
      throw new ApiException(HttpStatus.NOT_FOUND, "竞赛不存在或已下架");
    }
    String field = dto.get("field");
    String oldValue = fieldValue(comp, field);
    if (oldValue.equals(dto.get("newValue"))) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "建议值与当前值相同");
    }
    Correction c = new Correction();
    c.setCompetitionId(competitionId);
    c.setSubmitterId(userId);
    c.setField(field);
    c.setOldValue(oldValue);
    c.setNewValue(dto.get("newValue"));
    c.setEvidence(dto.get("evidence"));
    c.setStatus(CorStatus.PENDING);
    c = cors.save(c);
    return Map.of("id", c.getId(), "status", c.getStatus().name());
  }

  static String fieldValue(Competition c, String field) {
    Object v = switch (field) {
      case "name" -> c.getName();
      case "organizer" -> c.getOrganizer();
      case "url" -> c.getUrl();
      case "signupUrl" -> c.getSignupUrl();
      case "enrollStart" -> AppUtil.d(c.getEnrollStart());
      case "enrollEnd" -> AppUtil.d(c.getEnrollEnd());
      case "compStart" -> AppUtil.d(c.getCompStart());
      case "compEnd" -> AppUtil.d(c.getCompEnd());
      case "fee" -> String.valueOf(c.getFee());
      case "target" -> c.getTarget();
      default -> null;
    };
    return v == null ? "" : String.valueOf(v);
  }

  public List<Map<String, Object>> listPending() {
    Map<Integer, Competition> compById = new HashMap<>();
    Map<Integer, String> nickById = new HashMap<>();
    users.findAll().forEach(u -> nickById.put(u.getId(), u.getNickname()));
    List<Map<String, Object>> out = new ArrayList<>();
    for (Correction c : cors.findByStatusOrderByCreatedAtDesc(CorStatus.PENDING)) {
      compById.computeIfAbsent(c.getCompetitionId(), id -> comps.findById(id).orElse(null));
      Competition comp = compById.get(c.getCompetitionId());
      Map<String, Object> m = new LinkedHashMap<>();
      m.put("id", c.getId());
      m.put("competition", comp == null ? null : Map.of(
          "id", comp.getId(), "name", comp.getName(),
          "abbr", comp.getAbbr() == null ? "" : comp.getAbbr()));
      m.put("submitter", Map.of("nickname", nickById.getOrDefault(c.getSubmitterId(), "用户")));
      m.put("field", c.getField());
      m.put("oldValue", c.getOldValue());
      m.put("newValue", c.getNewValue());
      m.put("evidence", c.getEvidence());
      m.put("status", c.getStatus().name());
      m.put("createdAt", AppUtil.dt(c.getCreatedAt()));
      out.add(m);
    }
    return out;
  }

  @Transactional
  public Map<String, Object> review(int id, int adminId, String action, String reason) {
    Correction cor = cors.findById(id).orElse(null);
    if (cor == null || cor.getStatus() != CorStatus.PENDING) {
      throw new ApiException(HttpStatus.NOT_FOUND, "纠错不存在或已处理");
    }
    Competition comp = comps.findById(cor.getCompetitionId()).orElseThrow();
    String label = comp.getAbbr() != null && !comp.getAbbr().isBlank() ? comp.getAbbr() : comp.getName();

    if ("reject".equals(action)) {
      if (reason == null || reason.isBlank()) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "驳回理由必填");
      }
      cor.setStatus(CorStatus.REJECTED);
      cor.setRejectReason(reason);
      cor.setReviewerId(adminId);
      cors.save(cor);
      log(adminId, "驳回纠错", "correction", id, null, Map.of("reason", reason));
      notifications.push(cor.getSubmitterId(), "纠错建议被驳回",
          "你对「" + label + "」的纠错建议被驳回：" + reason, "correction", id);
      return Map.of("status", "REJECTED");
    }

    String field = cor.getField();
    applyField(comp, field, cor.getNewValue());
    comps.save(comp);

    cn.saiji.entity.CompetitionVersion v = new cn.saiji.entity.CompetitionVersion();
    v.setCompetitionId(cor.getCompetitionId());
    v.setField(field);
    v.setOldValue(cor.getOldValue());
    v.setNewValue(cor.getNewValue());
    v.setOperatorId(adminId);
    v.setFromCorrectionId(id);
    versions.save(v);

    cor.setStatus(CorStatus.ADOPTED);
    cor.setReviewerId(adminId);
    cors.save(cor);

    log(adminId, "采纳纠错", "competition", cor.getCompetitionId(),
        Map.of("field", field, "value", cor.getOldValue()),
        Map.of("field", field, "value", cor.getNewValue()));

    notifications.push(cor.getSubmitterId(), "纠错建议已采纳",
        "你对「" + label + "」的纠错建议已被采纳，信息已更正并记录版本历史。",
        "competition", cor.getCompetitionId());

    Map<String, Object> resp = new LinkedHashMap<>();
    resp.put("status", "ADOPTED");
    resp.put("competition", Map.of("id", comp.getId()));
    return resp;
  }

  /** 字段值类型转换（纠错采纳时把字符串写回强类型列） */
  private static void applyField(Competition c, String field, String value) {
    switch (field) {
      case "name" -> c.setName(value);
      case "organizer" -> c.setOrganizer(value);
      case "url" -> c.setUrl(value);
      case "signupUrl" -> c.setSignupUrl(value == null || value.isEmpty() ? null : value);
      case "enrollStart" -> c.setEnrollStart(parseDate(value));
      case "enrollEnd" -> c.setEnrollEnd(parseDate(value));
      case "compStart" -> c.setCompStart(parseDate(value));
      case "compEnd" -> c.setCompEnd(parseDate(value));
      case "fee" -> {
        try {
          c.setFee(Integer.parseInt(value));
        } catch (Exception e) {
          c.setFee(0);
        }
      }
      case "target" -> c.setTarget(value);
      default -> throw new ApiException(HttpStatus.BAD_REQUEST, "不支持修正该字段");
    }
  }

  private static java.time.LocalDateTime parseDate(String v) {
    return v == null || v.isBlank() ? null : LocalDate.parse(v).atStartOfDay();
  }

  private void log(int adminId, String action, String targetType, int targetId, Object before, Object after) {
    cn.saiji.entity.AuditLog l = new cn.saiji.entity.AuditLog();
    l.setAdminId(adminId);
    l.setAction(action);
    l.setTargetType(targetType);
    l.setTargetId(targetId);
    l.setBefore(AppUtil.jsonString(before));
    l.setAfter(AppUtil.jsonString(after));
    logs.save(l);
  }
}
