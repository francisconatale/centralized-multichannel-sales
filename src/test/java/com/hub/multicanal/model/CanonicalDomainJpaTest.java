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
    void shouldPersistProductVariantAndStockWithJsonbAttributes() {
        Product product = productRepository.save(
                new Product("Remera Básica", "Algodón peinado", "HubBrand", Map.of("gender", "Hombre"))
        );
        Variant variant = variantRepository.save(
                new Variant(product, "REM-NEG-M", "7791234567890", new BigDecimal("15000.00"), null, true, 250, null)
        );
        Warehouse warehouse = warehouseRepository.save(new Warehouse("Principal", true));
        WarehouseStock stock = warehouseStockRepository.save(new WarehouseStock(variant, warehouse, 10));

        stock.adjustQuantity(-2);
        warehouseStockRepository.saveAndFlush(stock);

        assertThat(variantRepository.findBySku("REM-NEG-M")).isPresent();
        assertThat(warehouseStockRepository.findByVariantIdAndWarehouseId(variant.getId(), warehouse.getId()))
                .get()
                .extracting(WarehouseStock::getQuantity)
                .isEqualTo(8);
    }

    @Test
    void shouldRejectDuplicateSku() {
        Product product = productRepository.save(new Product("Taza", null, null, null));
        variantRepository.saveAndFlush(new Variant(product, "TAZA-01", null, new BigDecimal("5000.00"), null, true, null, null));

        Variant duplicate = new Variant(product, "TAZA-01", null, new BigDecimal("6000.00"), null, true, null, null);
        assertThatThrownBy(() -> variantRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldEnforceDomainInvariants() {
        Product product = new Product("Gorra", null, null, null);

        assertThatThrownBy(() -> new Variant(product, "GOR-01", null, new BigDecimal("-10"), null, true, null, null))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new Variant(product, "GOR-01", null, new BigDecimal("100"), new BigDecimal("120"), true, null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
