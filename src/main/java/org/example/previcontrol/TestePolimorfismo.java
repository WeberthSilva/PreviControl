
package org.example.previcontrol;

import org.example.previcontrol.model.Advogado;
import org.example.previcontrol.model.Cliente;
import org.example.previcontrol.model.Pessoa;

import java.time.LocalDate;

public class TestePolimorfismo {

    public static void main(String[] args) {

        Cliente cliente = new Cliente(
                "Carlos Silva",
                "12345678900",
                "62999999999",
                LocalDate.of(1995, 5, 10),
                "Cliente de teste"
        );

        Advogado advogado = new Advogado(
                "Ana Souza",
                "98765432100",
                "62988888888",
                "OAB/GO 12345"
        );

        // As duas classes são tratadas pelo mesmo tipo: Pessoa.
        Pessoa pessoa1 = cliente;
        Pessoa pessoa2 = advogado;

        exibirPessoa(pessoa1);
        exibirPessoa(pessoa2);
    }

    public static void exibirPessoa(Pessoa pessoa) {

        System.out.println("----------------------------");
        System.out.println("Nome: " + pessoa.getNome());
        System.out.println("CPF: " + pessoa.getCpf());
        System.out.println("Telefone: " + pessoa.getTelefone());
        System.out.println("Tipo: " + pessoa.getClass().getSimpleName());
    }
}
