package com.techno.producer.repository;

import com.techno.producer.model.VideoData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VideoDataRepository extends JpaRepository<VideoData, String> {
} 