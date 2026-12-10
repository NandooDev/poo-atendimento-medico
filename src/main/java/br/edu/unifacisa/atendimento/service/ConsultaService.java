package br.edu.unifacisa.atendimento.service;

import br.edu.unifacisa.atendimento.dao.ConsultaDAO;
import br.edu.unifacisa.atendimento.dao.UsuarioDAO;
import br.edu.unifacisa.atendimento.exception.RegraNegocioException;
import br.edu.unifacisa.atendimento.model.*;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;

public class ConsultaService {
    private final ConsultaDAO consultas;
    private final UsuarioDAO usuarios;
    private final Clock relogio;

    public ConsultaService() { this(new ConsultaDAO(), new UsuarioDAO(), Clock.systemDefaultZone()); }
    public ConsultaService(ConsultaDAO consultas, UsuarioDAO usuarios, Clock relogio) {
        this.consultas = Objects.requireNonNull(consultas);
        this.usuarios = Objects.requireNonNull(usuarios);
        this.relogio = Objects.requireNonNull(relogio);
    }

    public Consulta agendar(int pacienteId, int medicoId, LocalDateTime dataHora) {
        if (dataHora == null || !dataHora.isAfter(LocalDateTime.now(relogio)))
            throw new RegraNegocioException("O agendamento deve ter data e hora futuras.");
        Usuario paciente = usuarios.buscarPorId(pacienteId).orElseThrow(() -> new RegraNegocioException("Paciente não encontrado."));
        Usuario medico = usuarios.buscarPorId(medicoId).orElseThrow(() -> new RegraNegocioException("Médico não encontrado."));
        if (!(paciente instanceof Paciente p) || !(medico instanceof Medico m))
            throw new RegraNegocioException("Informe um paciente e um médico válidos.");
        if (consultas.existeHorario(medicoId, dataHora, 0))
            throw new RegraNegocioException("O médico já possui consulta nesse horário.");
        Consulta consulta = new Consulta(0, p, m, dataHora, StatusConsulta.AGENDADA, null);
        consultas.inserir(consulta);
        return consulta;
    }

    public Consulta cancelar(int id) {
        Consulta consulta = localizar(id);
        consulta.cancelar();
        consultas.atualizarSituacao(consulta, StatusConsulta.AGENDADA);
        return consulta;
    }

    public Consulta registrarAtendimento(int id, int medicoId, String observacoes) {
        Consulta consulta = localizar(id);
        Usuario usuario = usuarios.buscarPorId(medicoId).orElseThrow(() -> new RegraNegocioException("Médico não encontrado."));
        if (!(usuario instanceof Medico medico)) throw new RegraNegocioException("Somente um médico pode registrar atendimento.");
        consulta.registrarAtendimento(medico, observacoes);
        consultas.atualizarSituacao(consulta, StatusConsulta.AGENDADA);
        return consulta;
    }

    private Consulta localizar(int id) {
        return consultas.buscarPorId(id).orElseThrow(() -> new RegraNegocioException("Consulta não encontrada."));
    }
}
