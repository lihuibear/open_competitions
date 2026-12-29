package cn.saiji.service;

import cn.saiji.config.GlobalExceptionHandler.ApiException;
import cn.saiji.entity.Comment;
import cn.saiji.entity.CommentStatus;
import cn.saiji.entity.Competition;
import cn.saiji.entity.UserStatus;
import cn.saiji.repo.CommentRepo;
import cn.saiji.repo.CompetitionRepo;
import cn.saiji.repo.UserRepo;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class CommentsService {

  private final CommentRepo comments;
  private final CompetitionRepo comps;
  private final UserRepo users;
  private final ModerationService moderation;

  public CommentsService(CommentRepo comments, CompetitionRepo comps, UserRepo users,
      ModerationService moderation) {
    this.comments = comments;
    this.comps = comps;
    this.users = users;
    this.moderation = moderation;
  }

  public Map<String, Object> create(int competitionId, int userId, String content) {
    Competition comp = comps.findById(competitionId).orElse(null);
    if (comp == null || Boolean.TRUE.equals(comp.getOffline())) {
      throw new ApiException(HttpStatus.NOT_FOUND, "竞赛不存在或已下架");
    }
    UserStatus st = users.findById(userId).map(u -> u.getStatus()).orElse(null);
    if (st == UserStatus.MUTED) throw new ApiException(HttpStatus.FORBIDDEN, "账号已被禁言");
    if (st == UserStatus.BANNED) throw new ApiException(HttpStatus.FORBIDDEN, "账号已被封禁");

    ModerationService.Result m = moderation.moderate(content, userId, false);
    if ("block".equals(m.decision())) {
      return Map.of("status", "blocked");
    }

    boolean isReplace = "replace".equals(m.decision());
    String machineNote = "review".equals(m.decision()) ? ModerationService.hitNote(m.hits()) : null;

    Comment saved = new Comment();
    saved.setCompetitionId(competitionId);
    saved.setUserId(userId);
    saved.setContent(content);
    saved.setFilteredContent(isReplace ? m.masked() : null);
    saved.setStatus("review".equals(m.decision()) ? CommentStatus.PENDING : CommentStatus.APPROVED);
    saved.setBlockedReason(machineNote);
    saved = comments.save(saved);

    Map<String, Object> resp = new LinkedHashMap<>();
    resp.put("id", saved.getId());
    resp.put("status", "review".equals(m.decision()) ? "pending" : "approved");
    if (isReplace) resp.put("maskedContent", m.masked());
    return resp;
  }

  /** 用户举报：达 3 条自动隐藏并进入人工复核 */
  public Map<String, Object> report(int commentId) {
    Comment c = comments.findById(commentId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "评论不存在"));
    int reports = c.getReports() + 1;
    boolean flagged = reports >= 3 && c.getStatus() == CommentStatus.APPROVED;
    c.setReports(reports);
    if (flagged) c.setStatus(CommentStatus.FLAGGED);
    comments.save(c);
    Map<String, Object> resp = new LinkedHashMap<>();
    resp.put("reports", reports);
    if (flagged) resp.put("status", "FLAGGED");
    resp.put("autoHidden", flagged);
    return resp;
  }
}
