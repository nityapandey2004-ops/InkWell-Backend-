package com.inkwell.newsletter.repository;

import com.inkwell.newsletter.entity.Subscriber;
import com.inkwell.newsletter.entity.SubscriberStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubscriberRepository extends JpaRepository<Subscriber, Long> {
    
    Optional<Subscriber> findByEmail(String email);
    
    Optional<Subscriber> findByUserId(Long userId);
    
    List<Subscriber> findByStatus(SubscriberStatus status);
    
    Optional<Subscriber> findByToken(String token);
    
    boolean existsByEmail(String email);
    
    int countByStatus(SubscriberStatus status);
    
    void deleteBySubscriberId(Long subscriberId);
}
