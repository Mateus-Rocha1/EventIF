package com.eventif.service;

import com.eventif.dto.CertificadoDto;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;

// EX03: gera o certificado em PDF a partir do mesmo CertificadoDto usado na página HTML.
@Service
public class CertificadoPdfService {

    public byte[] gerar(CertificadoDto certificado) {
        Font titulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 28);
        Font texto = FontFactory.getFont(FontFactory.HELVETICA, 14);
        Font destaque = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14);

        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.A4.rotate(), 60, 60, 60, 60);
        try {
            PdfWriter.getInstance(documento, saida);
            documento.open();

            Paragraph cabecalho = new Paragraph("Certificado de participação", titulo);
            cabecalho.setAlignment(Element.ALIGN_CENTER);
            cabecalho.setSpacingAfter(30);
            documento.add(cabecalho);

            Paragraph corpo = new Paragraph("Certificamos que ", texto);
            corpo.add(new com.lowagie.text.Chunk(certificado.nomeParticipante(), destaque));
            corpo.add(new com.lowagie.text.Chunk(" participou do evento ", texto));
            corpo.add(new com.lowagie.text.Chunk(certificado.tituloEvento(), destaque));
            corpo.add(new com.lowagie.text.Chunk(", com presença registrada nas seguintes atividades:", texto));
            corpo.setSpacingAfter(15);
            documento.add(corpo);

            for (CertificadoDto.AtividadeCertificadaDto atividade : certificado.atividades()) {
                documento.add(new Paragraph("• " + atividade.titulo() + " — " + atividade.cargaHoraria() + " h", texto));
            }

            Paragraph total = new Paragraph("Carga horária total: " + certificado.cargaHorariaTotal() + " horas", destaque);
            total.setSpacingBefore(20);
            documento.add(total);
        } catch (Exception ex) {
            throw new IllegalStateException("Não foi possível gerar o certificado em PDF.", ex);
        } finally {
            if (documento.isOpen()) {
                documento.close();
            }
        }
        return saida.toByteArray();
    }
}
