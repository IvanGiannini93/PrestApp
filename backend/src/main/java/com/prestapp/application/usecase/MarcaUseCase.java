package com.prestapp.application.usecase;

import com.prestapp.application.dto.response.PrestamistaPublicoResponse;
import com.prestapp.application.exception.BusinessException;
import com.prestapp.application.exception.ResourceNotFoundException;
import com.prestapp.application.service.MarcaDelPrestamista;
import com.prestapp.application.tenant.OperacionDePlataforma;
import com.prestapp.domain.model.LogoPrestamista;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.repository.LogoPrestamistaRepository;
import com.prestapp.domain.repository.PrestamistaRepository;
import com.prestapp.application.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.stream.IntStream;

/**
 * Marca del prestamista: la ven todos sus usuarios (panel y portal) y su admin cambia el logo.
 */
@Service
@RequiredArgsConstructor
public class MarcaUseCase {

    /** Tope del logo: alcanza de sobra para una imagen de 512 px. */
    public static final int MAXIMO_LOGO_BYTES = 200 * 1024;

    private final MarcaDelPrestamista marcas;
    private final PrestamistaRepository prestamistaRepository;
    private final LogoPrestamistaRepository logos;
    private final CurrentUser currentUser;
    private final Clock clock;

    /**
     * @return marca del prestamista del usuario
     */
    @Transactional(readOnly = true)
    public PrestamistaPublicoResponse actual() {
        return marcas.de(prestamistaActual());
    }

    /**
     * Guarda (o reemplaza) el logo del prestamista del admin. El tipo sale del contenido, no del nombre ni del tipo
     * que declara el navegador: solo PNG, JPEG o WebP (un SVG puede traer scripts).
     *
     * @param contenido bytes de la imagen
     * @return marca con el logo nuevo
     * @throws BusinessException si está vacío, supera {@link #MAXIMO_LOGO_BYTES} o no es PNG, JPEG ni WebP
     */
    @Transactional
    public PrestamistaPublicoResponse subirLogo(byte[] contenido) {
        if (contenido == null || contenido.length == 0) {
            throw new BusinessException("Elegí una imagen para el logo");
        }
        if (contenido.length > MAXIMO_LOGO_BYTES) {
            throw new BusinessException("El logo no puede superar los 200 KB");
        }
        String tipo = tipoDeImagen(contenido);
        if (tipo == null) {
            throw new BusinessException("El logo tiene que ser una imagen PNG, JPG o WebP");
        }
        Prestamista prestamista = prestamistaActual();
        LogoPrestamista logo = logos.findByPrestamistaId(prestamista.getId())
                .orElseGet(() -> LogoPrestamista.builder().prestamistaId(prestamista.getId()).build());
        logo.setContenido(contenido);
        logo.setTipo(tipo);
        logo.setUpdatedAt(LocalDateTime.now(clock));
        logos.save(logo);
        return marcas.de(prestamista);
    }

    /**
     * Saca el logo del prestamista del admin (vuelven las iniciales).
     *
     * @return marca sin logo
     */
    @Transactional
    public PrestamistaPublicoResponse borrarLogo() {
        Prestamista prestamista = prestamistaActual();
        logos.deleteByPrestamistaId(prestamista.getId());
        return marcas.de(prestamista);
    }

    /**
     * @param slug prestamista (su subdominio)
     * @return su logo, para servirlo sin sesión (login)
     * @throws ResourceNotFoundException si el prestamista no existe o no tiene logo
     */
    @OperacionDePlataforma
    @Transactional(readOnly = true)
    public LogoPrestamista logoPublico(String slug) {
        return prestamistaRepository.findBySlug(Prestamista.normalizarSlug(slug))
                .flatMap(prestamista -> logos.findByPrestamistaId(prestamista.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("El prestamista '" + slug + "' no tiene logo"));
    }

    private Prestamista prestamistaActual() {
        long id = currentUser.prestamistaRequerido();
        return prestamistaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el prestamista " + id));
    }

    /** Tipo MIME según la firma del archivo, o {@code null} si no es PNG, JPEG ni WebP. */
    static String tipoDeImagen(byte[] b) {
        if (empiezaCon(b, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
            return "image/png";
        }
        if (empiezaCon(b, 0, 0xFF, 0xD8, 0xFF)) {
            return "image/jpeg";
        }
        if (b.length >= 12 && "RIFF".equals(ascii(b, 0)) && "WEBP".equals(ascii(b, 8))) {
            return "image/webp";
        }
        return null;
    }

    private static boolean empiezaCon(byte[] b, int desde, int... firma) {
        if (b.length < desde + firma.length) {
            return false;
        }
        return IntStream.range(0, firma.length).allMatch(i -> (b[desde + i] & 0xFF) == firma[i]);
    }

    private static String ascii(byte[] b, int desde) {
        return new String(b, desde, 4, StandardCharsets.US_ASCII);
    }
}
