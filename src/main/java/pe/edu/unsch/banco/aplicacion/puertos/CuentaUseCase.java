package pe.edu.unsch.banco.aplicacion.puertos;

import java.math.BigDecimal;

public interface CuentaUseCase {

    void registrar(String titular, BigDecimal saldoInicial);

    void depositar(BigDecimal monto);

    void retirar(BigDecimal monto);

    String consultarTitular();

    BigDecimal consultarSaldo();

    boolean tieneCuentaActiva();
}
