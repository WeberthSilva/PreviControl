package org.example.previcontrol.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import org.example.previcontrol.model.enums.SituacaoPedido;
import org.example.previcontrol.model.enums.TipoAposentadoria;


@Entity
@Table(name = "PEDIDO_APOSENTADORIA")
public class PedidoAposentadoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, length = 60)
    private String protocolo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private TipoAposentadoria tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private SituacaoPedido situacao = SituacaoPedido.EM_ANDAMENTO;

    @Column(name = "data_abertura", nullable = false)
    private LocalDate dataAbertura;

    @Column(name = "valor_honorarios", precision = 12, scale = 2)
    private BigDecimal valorHonorarios;

    @Column(name = "documentos_pendentes", length = 500)
    private String documentosPendentes;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "advogado_id")
    private Advogado advogado;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "PEDIDO_DOCUMENTO",
            joinColumns = @JoinColumn(name = "pedido_id"),
            inverseJoinColumns = @JoinColumn(name = "documento_id")
    )
    private Set<Documento> documentos = new HashSet<>();



    public PedidoAposentadoria() {
    }

    public PedidoAposentadoria(
            String protocolo,
            TipoAposentadoria tipo,
            SituacaoPedido situacao,
            LocalDate dataAbertura,
            BigDecimal valorHonorarios,
            String documentosPendentes,
            Cliente cliente,
            Advogado advogado
    ) {
        this.protocolo = protocolo;
        this.tipo = tipo;
        this.situacao = situacao != null ? situacao : SituacaoPedido.EM_ANDAMENTO;
        this.dataAbertura = dataAbertura;
        this.valorHonorarios = valorHonorarios;
        this.documentosPendentes = documentosPendentes;
        this.cliente = cliente;
        this.advogado = advogado;
    }



    @Override
    public String toString() {
        return "Pedido #" + (id != null ? id : "-") + " - " + (protocolo != null ? protocolo : "Sem protocolo");
    }





    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getProtocolo() {
        return protocolo;
    }

    public void setProtocolo(String protocolo) {
        this.protocolo = protocolo;
    }

    public TipoAposentadoria getTipo() {
        return tipo;
    }

    public void setTipo(TipoAposentadoria tipo) {
        this.tipo = tipo;
    }

    public SituacaoPedido getSituacao() {
        return situacao;
    }

    public void setSituacao(SituacaoPedido situacao) {
        this.situacao = situacao;
    }

    public LocalDate getDataAbertura() {
        return dataAbertura;
    }

    public void setDataAbertura(LocalDate dataAbertura) {
        this.dataAbertura = dataAbertura;
    }

    public BigDecimal getValorHonorarios() {
        return valorHonorarios;
    }

    public void setValorHonorarios(BigDecimal valorHonorarios) {
        this.valorHonorarios = valorHonorarios;
    }

    public String getDocumentosPendentes() {
        return documentosPendentes;
    }

    public void setDocumentosPendentes(String documentosPendentes) {
        this.documentosPendentes = documentosPendentes;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public Advogado getAdvogado() {
        return advogado;
    }

    public void setAdvogado(Advogado advogado) {
        this.advogado = advogado;
    }


    public Set<Documento> getDocumentos() {
        return documentos;
    }

    public void adicionarDocumento(Documento documento) {
        if (documento != null && documentos.add(documento)) {
            documento.getPedidos().add(this);
        }
    }

    public void removerDocumento(Documento documento) {
        if (documento != null && documentos.remove(documento)) {
            documento.getPedidos().remove(this);
        }
    }
}