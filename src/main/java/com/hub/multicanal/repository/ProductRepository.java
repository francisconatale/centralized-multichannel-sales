package com.hub.multicanal.repository;

import com.hub.multicanal.model.canonical.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID> {
}
