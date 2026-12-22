package az.iktex.warehouse;

import az.iktex.warehouse.exception.WarehouseConnectionException;

// Supplier checked exception ata bilmir, ona görə öz interfeysimiz lazımdır
@FunctionalInterface
public interface ConnectionFactory {

    WarehouseConnection open() throws WarehouseConnectionException;
}
