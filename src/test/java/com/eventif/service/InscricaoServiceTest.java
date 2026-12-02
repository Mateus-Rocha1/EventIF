package com.eventif.service;

import com.eventif.exception.RegraDeNegocioException;
import com.eventif.model.Atividade;
import com.eventif.model.Evento;
import com.eventif.model.Inscricao;
import com.eventif.model.ListaEspera;
import com.eventif.model.Usuario;
import com.eventif.model.StatusEvento;
import com.eventif.repository.AtividadeRepository;
import com.eventif.repository.InscricaoRepository;
import com.eventif.repository.ListaEsperaRepository;
import com.eventif.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InscricaoServiceTest {

    private static final Long EVENTO_ID = 1L;
    private static final Long ATIVIDADE_ID = 2L;
    private static final Long PARTICIPANTE_ID = 3L;

    private InscricaoRepository inscricaoRepository;
    private AtividadeRepository atividadeRepository;
    private ListaEsperaRepository listaEsperaRepository;
    private InscricaoService service;
    private Evento evento;
    private Atividade atividade;

    @BeforeEach
    void preparar() {
        inscricaoRepository = mock(InscricaoRepository.class);
        atividadeRepository = mock(AtividadeRepository.class);
        listaEsperaRepository = mock(ListaEsperaRepository.class);
        service = new InscricaoService(inscricaoRepository, atividadeRepository,
                mock(EventoService.class), mock(UsuarioRepository.class), listaEsperaRepository);

        evento = new Evento();
        evento.setId(EVENTO_ID);
        evento.setStatus(StatusEvento.PUBLICADO);

        atividade = new Atividade();
        atividade.setId(ATIVIDADE_ID);
        atividade.setEvento(evento);
        atividade.setVagas(1);
        atividade.setInicio(LocalDateTime.now().plusDays(1));

        when(atividadeRepository.buscarParaInscricao(ATIVIDADE_ID)).thenReturn(Optional.of(atividade));
    }

    @Test
    void rn03NaoInscreveEmEventoNaoPublicado() {
        evento.setStatus(StatusEvento.RASCUNHO);

        assertThrows(RegraDeNegocioException.class,
                () -> service.inscrever(EVENTO_ID, ATIVIDADE_ID, PARTICIPANTE_ID));
        verify(inscricaoRepository, never()).save(any());
    }

    @Test
    void rn04NaoInscreveDuasVezesNaMesmaAtividade() {
        when(inscricaoRepository.existsByUsuario_IdAndAtividade_Id(PARTICIPANTE_ID, ATIVIDADE_ID)).thenReturn(true);

        assertThrows(RegraDeNegocioException.class,
                () -> service.inscrever(EVENTO_ID, ATIVIDADE_ID, PARTICIPANTE_ID));
        verify(inscricaoRepository, never()).save(any());
    }

    @Test
    void rn05NaoInscreveComVagasEsgotadas() {
        when(inscricaoRepository.countByAtividade_Id(ATIVIDADE_ID)).thenReturn(1L);

        assertThrows(RegraDeNegocioException.class,
                () -> service.inscrever(EVENTO_ID, ATIVIDADE_ID, PARTICIPANTE_ID));
        verify(inscricaoRepository, never()).save(any());
    }

    @Test
    void ex02NaoInscreveEmAtividadeComHorarioSobreposto() {
        atividade.setFim(atividade.getInicio().plusHours(2));
        when(inscricaoRepository.existsByUsuario_IdAndAtividade_InicioLessThanAndAtividade_FimGreaterThan(
                PARTICIPANTE_ID, atividade.getFim(), atividade.getInicio())).thenReturn(true);

        assertThrows(RegraDeNegocioException.class,
                () -> service.inscrever(EVENTO_ID, ATIVIDADE_ID, PARTICIPANTE_ID));
        verify(inscricaoRepository, never()).save(any());
    }

    @Test
    void rn06NaoCancelaDepoisDoInicioDaAtividade() {
        atividade.setInicio(LocalDateTime.now().minusHours(1));
        Inscricao inscricao = new Inscricao();
        inscricao.setAtividade(atividade);
        when(inscricaoRepository.findByIdAndUsuario_Id(10L, PARTICIPANTE_ID)).thenReturn(Optional.of(inscricao));

        assertThrows(RegraDeNegocioException.class, () -> service.cancelar(10L, PARTICIPANTE_ID));
        verify(inscricaoRepository, never()).delete(any());
    }

    @Test
    void ex01CancelamentoPromoveOPrimeiroDaListaDeEspera() {
        Inscricao inscricao = new Inscricao();
        inscricao.setAtividade(atividade);
        when(inscricaoRepository.findByIdAndUsuario_Id(10L, PARTICIPANTE_ID)).thenReturn(Optional.of(inscricao));
        when(inscricaoRepository.countByAtividade_Id(ATIVIDADE_ID)).thenReturn(0L);

        Usuario esperando = new Usuario();
        esperando.setId(99L);
        ListaEspera entrada = new ListaEspera();
        entrada.setUsuario(esperando);
        entrada.setAtividade(atividade);
        when(listaEsperaRepository.findByAtividade_IdOrderByDataHoraAscIdAsc(ATIVIDADE_ID)).thenReturn(List.of(entrada));

        service.cancelar(10L, PARTICIPANTE_ID);

        verify(inscricaoRepository).delete(inscricao);
        verify(inscricaoRepository).save(Mockito.argThat(nova -> nova.getUsuario() == esperando));
        verify(listaEsperaRepository).delete(entrada);
    }

    @Test
    void rn07CertificadoExigePresencaEmPeloMenosUmaAtividade() {
        when(inscricaoRepository.findByUsuario_IdAndPresenteTrueAndAtividade_Evento_IdOrderByAtividade_InicioAsc(
                PARTICIPANTE_ID, EVENTO_ID)).thenReturn(List.of());
        UsuarioRepository usuarios = mock(UsuarioRepository.class);
        when(usuarios.findById(PARTICIPANTE_ID)).thenReturn(Optional.of(new com.eventif.model.Usuario()));
        EventoService eventos = mock(EventoService.class);
        when(eventos.buscarTituloEventoEncerrado(EVENTO_ID)).thenReturn("Evento");
        InscricaoService servico = new InscricaoService(inscricaoRepository, atividadeRepository, eventos, usuarios, listaEsperaRepository);

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> servico.buscarCertificado(EVENTO_ID, PARTICIPANTE_ID));
        assertEquals("Certificado exige presença em pelo menos uma atividade.", erro.getMessage());
    }
}
