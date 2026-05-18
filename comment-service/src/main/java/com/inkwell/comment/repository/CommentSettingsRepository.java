package com.inkwell.comment.repository;

import com.inkwell.comment.entity.CommentSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentSettingsRepository extends JpaRepository<CommentSettings, Long> {
}
