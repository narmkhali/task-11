# Sifariş Emalı və Anbar Sistemi

E-ticarət anbarının sifarişlərini ardıcıl emal edən konsol proqramı. Java 17 və ya daha yeni versiya lazımdır, xarici kitabxana yoxdur.

## İşə salmaq

IntelliJ: qovluğu açın, SDK seçin, `Main` sinfini işə salın.

Terminal (Git Bash):

```
javac -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out az.iktex.warehouse.Main
```

## Quruluş

| Paket / sinif | Nə edir |
|---|---|
| `exception` | `WarehouseException` və ondan törəyən 3 checked exception, `CriticalSystemFailureException` |
| `model` | `Product`, `Order`, `OrderStatus`, `OrderResult` |
| `WarehouseConnection` | `AutoCloseable`, 10% ehtimalla qoşulma xətası |
| `Warehouse` | Collection-lar və `processOrder` |
| `ConnectionFactory` | checked exception atan `@FunctionalInterface` |
| `Main` | test ssenariləri |

## Test ssenariləri

| Sifariş | Ssenari | Nəticə |
|---|---|---|
| S1, S8 | Normal sifariş | COMPLETED |
| S2 | Məhsul yoxdur | `InvalidOrderException` |
| S3 | Stok çatmır | `ProductOutOfStockException` |
| S4 | Bağlantı xətası | `WarehouseConnectionException` |
| S5, S6, S7 | Eyni müştərinin 3 ardıcıl xətası | S7-də `CriticalSystemFailureException` |

## Qərarlar

- Ardıcıl xəta sayına hər üç checked exception daxildir, uğurlu sifariş onu sıfırlayır. Müştərinin ümumi uğursuz sifariş sayı ayrıca `Map`-də saxlanılır.
- Bağlantı xətası təsadüfidir. `Main` sabit seed işlədir ki, xəta hər dəfə 4-cü sifarişə düşsün. `new Warehouse()` tam təsadüfi işləyir.
- Stok yalnız bütün məhsullar yoxlanandan sonra azalır, yarımçıq sifariş qalmır.
- `PriorityQueue` içindəki məhsulun stoku dəyişəndə növbə özü yenilənmir, ona görə məhsul çıxarılıb yenidən əlavə olunur.

## Bonuslar

`findProduct` (Optional), `getOrdersByStatusAndDate` (`comparing().thenComparing()`), `writeLogs` (`FileWriter`), `printLowStockProducts`, `ConnectionFactory`.
