package org.example.previcontrol;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.example.previcontrol.dao.AdvogadoDAO;
import org.example.previcontrol.dao.ClienteDAO;
import org.example.previcontrol.dao.JpaUtil;
import org.example.previcontrol.dao.PagamentoDAO;
import org.example.previcontrol.dao.PedidoDAO;
import org.example.previcontrol.model.Advogado;
import org.example.previcontrol.model.Cliente;
import org.example.previcontrol.model.Pagamento;
import org.example.previcontrol.model.PedidoAposentadoria;
import org.example.previcontrol.model.enums.SituacaoPedido;
import org.example.previcontrol.model.enums.StatusPagamento;
import org.example.previcontrol.model.enums.TipoAposentadoria;

public class TesteBanco {

    public static void main(String[] args) {
        ClienteDAO clienteDAO = new ClienteDAO();
        AdvogadoDAO advogadoDAO = new AdvogadoDAO();
        PedidoDAO pedidoDAO = new PedidoDAO();
        PagamentoDAO pagamentoDAO = new PagamentoDAO();

        long sufixo = System.currentTimeMillis() % 100000000000L;
        String cpfCliente = String.format("%011d", sufixo);
        String cpfAdvogado = String.format("%011d", (sufixo + 1) % 100000000000L);
        String oabTeste = "OAB/GO " + (System.currentTimeMillis() % 100000);
        String protocoloTeste = "PROT-2026-" + System.currentTimeMillis();

        try {
            Cliente cliente = new Cliente(
                    "Maria Silva",
                    cpfCliente,
                    "(62) 99999-0000",
                    LocalDate.of(1965, 5, 10),
                    "Cliente teste"
            );
            clienteDAO.salvar(cliente);

            Advogado advogado = new Advogado(
                    "Dr. João Souza",
                    cpfAdvogado,
                    "(62) 98888-0000",
                    oabTeste
            );
            advogadoDAO.salvar(advogado);

            PedidoAposentadoria pedido = new PedidoAposentadoria(
                    protocoloTeste,
                    TipoAposentadoria.IDADE,
                    SituacaoPedido.EM_ANDAMENTO,
                    LocalDate.now(),
                    new BigDecimal("2500.00"),
                    "RG, CPF, CNIS",
                    cliente,
                    advogado
            );
            pedidoDAO.salvar(pedido);

            Pagamento pagamento = new Pagamento(
                    pedido,
                    new BigDecimal("850.00"),
                    LocalDate.now().plusDays(15),
                    null,
                    StatusPagamento.PENDENTE
            );
            pagamentoDAO.salvar(pagamento);

            System.out.println("Clientes cadastrados: " + clienteDAO.listarTodos().size());
            System.out.println("Pedidos cadastrados: " + pedidoDAO.listarTodos().size());
            System.out.println("Pagamentos cadastrados: " + pagamentoDAO.listarTodos().size());
        } finally {
            JpaUtil.close();
        }
    }
}