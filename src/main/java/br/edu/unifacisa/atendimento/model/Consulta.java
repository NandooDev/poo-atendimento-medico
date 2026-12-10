package br.edu.unifacisa.atendimento.model;

import br.edu.unifacisa.atendimento.exception.RegraNegocioException;
import java.time.LocalDateTime;

public class Consulta {
    private int id;
    private Paciente paciente;
    private Medico medico;
    private LocalDateTime dataHora;
    private StatusConsulta status = StatusConsulta.AGENDADA;
    private String observacoes;

    public Consulta() { }

    public Consulta(int id, Paciente paciente, Medico medico, LocalDateTime dataHora,
                    StatusConsulta status, String observacoes) {
        setId(id);
        setPaciente(paciente);
        setMedico(medico);
        setDataHora(dataHora);
        if (status == null) throw new IllegalArgumentException("O status da consulta é obrigatório.");
        this.status = status;
        setObservacoes(observacoes);
    }

    public int getId() { return id; }
    public void setId(int id) {
        if (id < 0) throw new IllegalArgumentException("O id não pode ser negativo.");
        this.id = id;
    }

    public Paciente getPaciente() { return paciente; }
    public void setPaciente(Paciente paciente) {
        if (paciente == null) throw new IllegalArgumentException("A consulta precisa de um paciente.");
        this.paciente = paciente;
    }

    public Medico getMedico() { return medico; }
    public void setMedico(Medico medico) {
        if (medico == null) throw new IllegalArgumentException("A consulta precisa de um médico.");
        this.medico = medico;
    }

    public LocalDateTime getDataHora() { return dataHora; }
    public void setDataHora(LocalDateTime dataHora) {
        if (dataHora == null) throw new IllegalArgumentException("A data e hora da consulta são obrigatórias.");
        this.dataHora = dataHora;
    }

    public StatusConsulta getStatus() { return status; }
    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = observacoes; }

    public void cancelar() {
        if (status != StatusConsulta.AGENDADA) throw new RegraNegocioException("Somente uma consulta agendada pode ser cancelada.");
        status = StatusConsulta.CANCELADA;
    }

    public void registrarAtendimento(Medico responsavel, String observacoes) {
        if (status != StatusConsulta.AGENDADA) throw new RegraNegocioException("Somente uma consulta agendada pode ser realizada.");
        if (responsavel == null || responsavel.getId() <= 0 || medico == null || responsavel.getId() != medico.getId())
            throw new RegraNegocioException("Somente o médico da consulta pode registrar o atendimento.");
        if (observacoes == null || observacoes.isBlank()) throw new RegraNegocioException("As observações do atendimento são obrigatórias.");
        this.observacoes = observacoes.trim();
        status = StatusConsulta.REALIZADA;
    }

    @Override
    public String toString() {
        return "Consulta{id=" + id + ", paciente='" + paciente.getNome() + "', medico='" + medico.getNome()
                + "', dataHora=" + dataHora + ", status=" + status + ", observacoes='" + observacoes + "'}";
    }
}
