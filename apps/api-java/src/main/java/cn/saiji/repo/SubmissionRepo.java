package cn.saiji.repo;

import cn.saiji.entity.Submission;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubmissionRepo extends JpaRepository<Submission, Integer> {
  List<Submission> findByStatusOrderByCreatedAtDesc(cn.saiji.entity.SubStatus status);

  List<Submission> findByStatusNotOrderByCreatedAtDesc(cn.saiji.entity.SubStatus status);

  List<Submission> findTop20BySubmitterIdOrderByCreatedAtDesc(Integer submitterId);
}
