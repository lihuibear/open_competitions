package cn.saiji.web;

import cn.saiji.config.WebConfig;
import cn.saiji.service.AdminService;
import cn.saiji.service.CorrectionsService;
import cn.saiji.service.ModerationService;
import cn.saiji.service.SystemService;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin")
public class AdminController {

  private final AdminService admin;
  private final CorrectionsService corrections;

  public AdminController(AdminService admin, CorrectionsService corrections) {
    this.admin = admin;
    this.corrections = corrections;
  }

  private int uid() {
    return WebConfig.require().id();
  }

  @GetMapping("/stats")
  public Map<String, Object> stats() {
    return admin.stats();
  }

  @GetMapping("/logs")
  public Map<String, Object> logs(@RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer pageSize) {
    return admin.listLogs(page == null ? 1 : page, pageSize == null ? 20 : Math.min(pageSize, 100));
  }

  // ── 审核中心 ──
  @GetMapping("/review/submissions")
  public List<Map<String, Object>> reviewSubmissions() {
    return admin.listReviewSubmissions();
  }

  @PutMapping("/review/submissions/{id}")
  public Map<String, Object> reviewSubmission(@PathVariable int id, @RequestBody Map<String, Object> dto) {
    return admin.reviewSubmission(id, uid(), dto);
  }

  @GetMapping("/review/corrections")
  public List<Map<String, Object>> reviewCorrections() {
    return corrections.listPending();
  }

  @PutMapping("/review/corrections/{id}")
  public Map<String, Object> reviewCorrection(@PathVariable int id, @RequestBody Map<String, String> dto) {
    return corrections.review(id, uid(), dto.get("action"), dto.get("reason"));
  }

  @GetMapping("/review/comments")
  public List<Map<String, Object>> reviewComments() {
    return admin.listReviewComments();
  }

  @PutMapping("/review/comments/{id}")
  public Map<String, Object> reviewComment(@PathVariable int id, @RequestBody Map<String, String> dto) {
    return admin.reviewComment(id, uid(), dto.get("action"));
  }

  @GetMapping("/series-options")
  public List<Map<String, Object>> seriesOptions() {
    return admin.listSeriesOptions();
  }

  // ── 敏感词库 ──
  @GetMapping("/words")
  public List<cn.saiji.entity.SensitiveWord> words() {
    return admin.listWords();
  }

  @PostMapping("/words")
  @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.CREATED)
  public cn.saiji.entity.SensitiveWord createWord(@RequestBody Map<String, String> dto) {
    return admin.createWord(uid(), dto);
  }

  @PutMapping("/words/{id}/toggle")
  public Map<String, Object> toggleWord(@PathVariable int id, @RequestBody Map<String, Boolean> dto) {
    return admin.toggleWord(uid(), id, Boolean.TRUE.equals(dto.get("enabled")));
  }

  @DeleteMapping("/words/{id}")
  public Map<String, Object> deleteWord(@PathVariable int id) {
    return admin.deleteWord(uid(), id);
  }

  @PostMapping("/words/test")
  public Map<String, Object> testWord(@RequestBody Map<String, String> dto) {
    return admin.testWord(dto.get("text"));
  }

  // ── 分类管理 ──
  @GetMapping("/categories")
  public List<cn.saiji.entity.Category> categories() {
    return admin.listCategories();
  }

  @PostMapping("/categories")
  @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.CREATED)
  public cn.saiji.entity.Category createCategory(@RequestBody Map<String, Object> dto) {
    return admin.createCategory(uid(), dto);
  }

  @PutMapping("/categories/{id}")
  public cn.saiji.entity.Category updateCategory(@PathVariable int id, @RequestBody Map<String, Object> dto) {
    return admin.updateCategory(uid(), id, dto);
  }

  @DeleteMapping("/categories/{id}")
  public Map<String, Object> deleteCategory(@PathVariable int id) {
    return admin.deleteCategory(uid(), id);
  }

  // ── 竞赛管理 ──
  @GetMapping("/competitions")
  public Map<String, Object> competitions(@RequestParam(required = false) String q,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer pageSize) {
    return admin.listComps(q, page == null ? 1 : page, pageSize == null ? 20 : Math.min(pageSize, 100));
  }

  @PostMapping("/competitions/link-check")
  public Map<String, Object> linkCheck() {
    return admin.linkCheck(uid());
  }

  @PostMapping("/competitions/import")
  public Map<String, Object> importComps(@RequestBody Map<String, JsonNode> dto) {
    return admin.importComps(uid(), dto.get("items"));
  }

  @PutMapping("/competitions/{id}/offline")
  public Map<String, Object> toggleOffline(@PathVariable int id, @RequestBody Map<String, Boolean> dto) {
    return admin.toggleCompOffline(uid(), id, Boolean.TRUE.equals(dto.get("offline")));
  }

  @PutMapping("/competitions/{id}/edit")
  public Map<String, Object> editComp(@PathVariable int id, @RequestBody Map<String, Object> dto) {
    return admin.editComp(uid(), id, dto);
  }

  // ── 用户管理 ──
  @GetMapping("/users")
  public Map<String, Object> users(@RequestParam(required = false) String q,
      @RequestParam(required = false) Integer page,
      @RequestParam(required = false) Integer pageSize) {
    return admin.listUsers(q, page == null ? 1 : page, pageSize == null ? 20 : Math.min(pageSize, 100));
  }

  @PutMapping("/users/{id}/status")
  public Map<String, Object> userStatus(@PathVariable int id, @RequestBody Map<String, String> dto) {
    return admin.setUserStatus(uid(), id, dto.get("status"));
  }
}
