package az.iktex.warehouse;

import az.iktex.warehouse.exception.WarehouseConnectionException;

import java.net.ConnectException;
import java.util.Random;

public class WarehouseConnection implements AutoCloseable {

    private static final int FAILURE_PERCENT = 10;

    public WarehouseConnection() throws WarehouseConnectionException {
        this(new Random());
    }

    // Random kənardan verilə bilər ki, test eyni ardıcıllıqla təkrarlansın
    public WarehouseConnection(Random random) throws WarehouseConnectionException {
        if (random.nextInt(100) < FAILURE_PERCENT) {
            throw new WarehouseConnectionException("Anbar bazasına qoşulmaq olmadı", "ERR_CONN",
                    new ConnectException("Connection refused"));
        }
        System.out.println("Bağlantı açıldı.");
    }

    public void executeQuery(String query) {
        System.out.println("Sorğu: " + query);
    }

    @Override
    public void close() {
        System.out.println("Bağlantı bağlanıldı.");
    }
}
