package cn.saiji.repo;

import cn.saiji.entity.Comment;
import cn.saiji.entity.CommentStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepo extends JpaRepository<Comment, Integer> {
  List<Comment> findByCompetitionIdAndStatusOrderByCreatedAtDesc(Integer competitionId, CommentStatus status);

  List<Comment> findByStatusInOrderByCreatedAtDesc(List<CommentStatus> statuses);
}
