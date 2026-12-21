package com.wimab.taskmanagement.repository;

import com.wimab.taskmanagement.entity.Announcement;
import com.wimab.taskmanagement.enums.AnnouncementStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnnouncementRepository
        extends JpaRepository<Announcement, Long> {

    List<Announcement> findAllByOrderByCreatedAtDesc();

    List<Announcement> findByStatusOrderByCreatedAtDesc(
            AnnouncementStatus status
    );
}