package com.school.repository;

import com.school.model.Notice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NoticeRepository extends JpaRepository<Notice, Long> {
    Page<Notice> findByDeletedFalseOrderByNoticeDateDescIdDesc(Pageable pageable);
    List<Notice> findTop5ByDeletedFalseOrderByNoticeDateDescIdDesc();
    List<Notice> findByDeletedTrueOrderByDeletedAtDesc();
}
