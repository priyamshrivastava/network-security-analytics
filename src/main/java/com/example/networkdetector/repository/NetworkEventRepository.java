package com.example.networkdetector.repository;

import com.example.networkdetector.model.NetworkEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NetworkEventRepository extends JpaRepository<NetworkEvent, Long> {
}
