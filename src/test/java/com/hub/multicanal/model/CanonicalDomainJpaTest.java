package com.hub.multicanal.model;

import com.hub.multicanal.model.canonical.*;
import com.hub.multicanal.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CanonicalDomainJpaTest {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private VariantRepository variantRepository;

    @Autowired
    private WarehouseRepository warehouseRepository;

    @Autowired
    private WarehouseStockRepository warehouseStockRepository;

    @Test
    void shouldPersistProductVariantAndStockWithJsonbAttributes_whenValidDataIsSaved() {
        // Arrange
        Product product = productRepository.save(
                new Product("Remera Básica", "Algodón peinado", "HubBrand", Map.of("gender", "Hombre"))
        );
        Variant variant = variantRepository.save(
                new Variant(product, "REM-NEG-M", "7791234567890", new BigDecimal("15000.00"), null, true, 250, null)
        );
        Warehouse warehouse = warehouseRepository.save(new Warehouse("Principal", true));
        WarehouseStock stock = warehouseStockRepository.save(new WarehouseStock(variant, warehouse, 10));

        // Act
        stock.adjustQuantity(-2);
        warehouseStockRepository.saveAndFlush(stock);

        // Assert
        assertThat(variantRepository.findBySku("REM-NEG-M")).isPresent();
        assertThat(warehouseStockRepository.findByVariantIdAndWarehouseId(variant.getId(), warehouse.getId()))
                .get()
                .extracting(WarehouseStock::getQuantity)
                .isEqualTo(8);
    }

    @Test
    void shouldThrowDataIntegrityViolation_whenSavingVariantWithDuplicateSku() {
        // Arrange
        Product product = productRepository.save(Product.create("Taza"));
        variantRepository.saveAndFlush(Variant.create(product, "TAZA-01", new BigDecimal("5000.00")));
        Variant duplicate = Variant.create(product, "TAZA-01", new BigDecimal("6000.00"));

        // Act & Assert
        assertThatThrownBy(() -> variantRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldThrowIllegalArgumentException_whenVariantPriceIsNegativeOrPromotionalPriceExceedsBasePrice() {
        // Arrange
        Product product = Product.create("Gorra");

        // Act & Assert
        assertThatThrownBy(() -> Variant.create(product, "GOR-01", new BigDecimal("-10")))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new Variant(product, "GOR-01", "", new BigDecimal("100"), new BigDecimal("120"), true, null, Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
