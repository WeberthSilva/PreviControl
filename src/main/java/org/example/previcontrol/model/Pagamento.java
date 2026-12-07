package org.example.previcontrol.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.example.previcontrol.model.enums.FormaPagamento;
import org.example.previcontrol.model.enums.StatusPagamento;

@Entity
@Table(name = "PAGAMENTO")
public class Pagamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_id", nullable = false)
    private PedidoAposentadoria pedido;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(name = "data_vencimento")
    private LocalDate dataVencimento;

    @Column(name = "data_pagamento")
    private LocalDate dataPagamento;

    @Enumerated(EnumType.STRING)
    @Column(name = "forma_pagamento", length = 30)
    private FormaPagamento formaPagamento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusPagamento status = StatusPagamento.PENDENTE;

    public Pagamento() {
    }

    public Pagamento(
            PedidoAposentadoria pedido,
            BigDecimal valor,
            LocalDate dataVencimento,
            LocalDate dataPagamento,
            StatusPagamento status
    ) {
        this.pedido = pedido;
        this.valor = valor;
        this.dataVencimento = dataVencimento;
        this.dataPagamento = dataPagamento;
        this.status = status != null ? status : StatusPagamento.PENDENTE;
    }

    public Pagamento(
            PedidoAposentadoria pedido,
            BigDecimal valor,
            LocalDate dataVencimento,
            LocalDate dataPagamento,
            FormaPagamento formaPagamento,
            StatusPagamento status
    ) {
        this(pedido, valor, dataVencimento, dataPagamento, status);
        this.formaPagamento = formaPagamento;
    }

    public void marcarComoPago(LocalDate dataPagamento) {
        this.dataPagamento = dataPagamento != null ? dataPagamento : LocalDate.now();
        this.status = StatusPagamento.PAGO;
    }

    public void marcarComoPago(LocalDate dataPagamento, FormaPagamento formaPagamento) {
        marcarComoPago(dataPagamento);
        if (formaPagamento != null) {
            this.formaPagamento = formaPagamento;
        }
    }

    public void verificarAtraso() {
        if (this.status == StatusPagamento.PENDENTE
                && this.dataVencimento != null
                && this.dataVencimento.isBefore(LocalDate.now())) {
            this.status = StatusPagamento.ATRASADO;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public PedidoAposentadoria getPedido() {
        return pedido;
    }

    public void setPedido(PedidoAposentadoria pedido) {
        this.pedido = pedido;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public void setValor(BigDecimal valor) {
        this.valor = valor;
    }

    public LocalDate getDataVencimento() {
        return dataVencimento;
    }

    public void setDataVencimento(LocalDate dataVencimento) {
        this.dataVencimento = dataVencimento;
    }

    public LocalDate getDataPagamento() {
        return dataPagamento;
    }

    public void setDataPagamento(LocalDate dataPagamento) {
        this.dataPagamento = dataPagamento;
    }

    public FormaPagamento getFormaPagamento() {
        return formaPagamento;
    }

    public void setFormaPagamento(FormaPagamento formaPagamento) {
        this.formaPagamento = formaPagamento;
    }

    public StatusPagamento getStatus() {
        return status;
    }

    public void setStatus(StatusPagamento status) {
        this.status = status;
    }
}