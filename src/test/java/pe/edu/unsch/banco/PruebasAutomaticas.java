
package pe.edu.unsch.banco;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import java.util.List;

import pe.edu.unsch.banco.aplicacion.CuentaService;
import pe.edu.unsch.banco.aplicacion.puertos.CuentaUseCase;
import pe.edu.unsch.banco.aplicacion.puertos.MovimientoRepository;
import pe.edu.unsch.banco.infraestructura.salida.ArchivoMovimientoRepository;
import pe.edu.unsch.banco.infraestructura.salida.MemoriaMovimientoRepository;

/**
 * Laboratorio 07-B - Arquitectura Hexagonal.
 * Pruebas automaticas sin librerias externas.
 */
public final class PruebasAutomaticas {

    private PruebasAutomaticas() {
    }

    public static void main(String[] args) throws IOException {

        System.out.println("========================================");
        System.out.println(" LABORATORIO 07-B - ARQUITECTURA HEXAGONAL");
        System.out.println(" PRUEBAS AUTOMATICAS");
        System.out.println("========================================");
        System.out.println();

        MemoriaMovimientoRepository repo =
                new MemoriaMovimientoRepository();

        CuentaService s = new CuentaService(repo);

        // P01: Registrar cuenta
        s.registrar("Ana", new BigDecimal("1000"));

        comprobarSaldo(s, "1000.00", "P01");

        comprobar(
                repo.listarMovimientos().size() == 1,
                "P01: debe guardar el registro de cuenta"
        );

        imprimir("P01", "Cuenta registrada. Saldo S/ 1000.00");


        // P02: Deposito valido
        s.depositar(new BigDecimal("500"));

        comprobarSaldo(s, "1500.00", "P02");

        comprobar(
                repo.listarMovimientos().size() == 2,
                "P02: falta movimiento de deposito"
        );

        imprimir("P02", "Deposito de S/ 500. Saldo S/ 1500.00");


        // P03: Retiro valido
        s.retirar(new BigDecimal("200"));

        comprobarSaldo(s, "1300.00", "P03");

        comprobar(
                repo.listarMovimientos().size() == 3,
                "P03: falta movimiento de retiro"
        );

        imprimir("P03", "Retiro de S/ 200. Saldo S/ 1300.00");


        // P04: Retiro con fondos insuficientes
        comprobarError(
                () -> s.retirar(new BigDecimal("2000")),
                "P04"
        );

        comprobarSaldo(s, "1300.00", "P04");

        comprobar(
                repo.listarMovimientos().size() == 3,
                "P04: no debe registrar un retiro fallido"
        );

        imprimir("P04", "Retiro rechazado por fondos insuficientes");


        // P05: Deposito negativo
        comprobarError(
                () -> s.depositar(new BigDecimal("-10")),
                "P05"
        );

        comprobarSaldo(s, "1300.00", "P05");

        comprobar(
                repo.listarMovimientos().size() == 3,
                "P05: no debe registrar un deposito fallido"
        );

        imprimir("P05", "Deposito negativo rechazado");


        // P06: Adaptador de almacenamiento TXT
        Path archivo = Path.of("movimientos.txt");

        List<String> historialAnterior = leerHistorial(archivo);

        MovimientoRepository repoArchivo =
                new ArchivoMovimientoRepository();

        CuentaService servicioArchivo =
                new CuentaService(repoArchivo);

        ejecutarFlujo(servicioArchivo);

        comprobar(
                Files.exists(archivo),
                "P06: no se encontro movimientos.txt"
        );

        List<String> historialActual = leerHistorial(archivo);

        comprobar(
                historialActual.size() == historialAnterior.size() + 3,
                "P06: se esperaban tres nuevos movimientos"
        );

        comprobar(
                historialActual.subList(0, historialAnterior.size())
                        .equals(historialAnterior),
                "P06: se modifico el historial anterior"
        );

        List<String> nuevosMovimientos = historialActual.subList(
                historialAnterior.size(),
                historialActual.size()
        );

        comprobarHistorial(nuevosMovimientos, "P06");

        imprimir("P06", "Historial almacenado correctamente en TXT");


        // P07: Adaptador real en memoria
        List<String> historialMemoria = repo.listarMovimientos();

        comprobarHistorial(historialMemoria, "P07");

        imprimir("P07", "Tres movimientos almacenados en ArrayList");


        // P08: Intercambio de adaptadores
        CuentaUseCase puertoArchivo = servicioArchivo;
        CuentaUseCase puertoMemoria = s;

        comprobar(
                puertoArchivo.consultarSaldo().compareTo(
                        puertoMemoria.consultarSaldo()
                ) == 0,
                "P08: los adaptadores producen saldos diferentes"
        );

        comprobar(
                puertoArchivo.consultarTitular().equals(
                        puertoMemoria.consultarTitular()
                ),
                "P08: los titulares son diferentes"
        );

        comprobarSaldo(servicioArchivo, "1300.00", "P08");
        comprobarSaldo(s, "1300.00", "P08");

        imprimir("P08", "Intercambio TXT - Memoria exitoso");


        // Validaciones complementarias del Laboratorio 07-A

        comprobarError(
                () -> s.registrar("Luis", new BigDecimal("50")),
                "Validacion de cuenta activa"
        );

        comprobar(
                s.consultarTitular().equals("Ana"),
                "No se debe reemplazar la cuenta activa"
        );

        comprobarSaldo(s, "1300.00", "Cuenta activa");

        comprobar(
                repo.listarMovimientos().size() == 3,
                "No se debe registrar una segunda cuenta rechazada"
        );

        CuentaService reiniciado = new CuentaService(repo);

        comprobar(
                !reiniciado.tieneCuentaActiva(),
                "No se debe restaurar automaticamente la cuenta"
        );

        comprobarError(
                reiniciado::consultarSaldo,
                "Validacion de reinicio"
        );

        MemoriaMovimientoRepository nuevaMemoria =
                new MemoriaMovimientoRepository();

        comprobar(
                nuevaMemoria.listarMovimientos().isEmpty(),
                "Un nuevo adaptador en memoria debe estar vacio"
        );

        System.out.println();
        System.out.println("Validaciones complementarias: OK");
        System.out.println("========================================");
        System.out.println("RESULTADO: 8/8 CASOS SUPERADOS");
        System.out.println("========================================");
    }


    private static void ejecutarFlujo(CuentaService servicio) {

        servicio.registrar("Ana", new BigDecimal("1000"));
        servicio.depositar(new BigDecimal("500"));
        servicio.retirar(new BigDecimal("200"));
    }


    private static List<String> leerHistorial(Path archivo)
            throws IOException {

        if (!Files.exists(archivo)) {
            return List.of();
        }

        return Files.readAllLines(archivo);
    }


    private static void comprobarHistorial(
            List<String> historial, String caso) {

        comprobar(
                historial.size() == 3,
                caso + ": deben existir tres movimientos"
        );

        comprobar(
                historial.get(0).contains("Ana")
                        && historial.get(0).contains("1000"),
                caso + ": falta registro de cuenta"
        );

        comprobar(
                historial.get(1).contains("Ana")
                        && historial.get(1).contains("500")
                        && historial.get(1).contains("1500"),
                caso + ": falta deposito"
        );

        comprobar(
                historial.get(2).contains("Ana")
                        && historial.get(2).contains("200")
                        && historial.get(2).contains("1300"),
                caso + ": falta retiro"
        );
    }


    private static void comprobarSaldo(
            CuentaService servicio,
            String esperado,
            String caso) {

        comprobar(
                servicio.consultarSaldo().compareTo(
                        new BigDecimal(esperado)
                ) == 0,
                caso + ": saldo inesperado: "
                        + servicio.consultarSaldo()
        );
    }


    private static void comprobarError(
            Runnable operacion, String caso) {

        try {
            operacion.run();

            throw new AssertionError(
                    caso + ": se esperaba una excepcion"
            );

        } catch (IllegalArgumentException |
                 IllegalStateException correcto) {

            // El rechazo es el resultado esperado.
        }
    }


    private static void comprobar(
            boolean condicion, String error) {

        if (!condicion) {
            throw new AssertionError(error);
        }
    }


    private static void imprimir(
            String caso, String resultado) {

        System.out.println(caso + " OK - " + resultado);
    }
}
