package com.uniconnect.helpdesk.repository;

import com.uniconnect.helpdesk.entity.Attachment;
import com.uniconnect.helpdesk.entity.Reply;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AttachmentRepository extends JpaRepository<Attachment, Long> {

    // Fetch all attachments for a reply
    List<Attachment> findByReply(Reply reply);

    // Fetch by replyId (alternative)
    List<Attachment> findByReply_Id(Long replyId);
}
