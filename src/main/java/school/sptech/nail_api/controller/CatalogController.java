package school.sptech.nail_api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Encoding;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import school.sptech.nail_api.dto.service.*;
import school.sptech.nail_api.service.CatalogService;

import java.util.List;

/** Publica as consultas e as operações administrativas do catálogo. */
@RestController
@RequestMapping({"/catalog", "/services"})
@Tag(name = "Catálogo", description = "Use /catalog como caminho principal. /services atende ao contrato anterior do frontend.")
public class CatalogController {
    /** Coordena as regras de visibilidade, opções e imagens do catálogo. */
    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) { this.catalogService = catalogService; }

    /** Retorna os cartões que podem aparecer no catálogo público. */
    @Operation(summary = "Listar serviços ativos")
    @GetMapping
    public ResponseEntity<List<ServiceResponse>> listActive() {
        return ResponseEntity.ok(catalogService.listActive());
    }

    /** Inclui os registros desativados para o perfil administrativo informado. */
    @Operation(summary = "Listar todos os serviços", description = "Inclui serviços desativados.")
    @ApiResponse(responseCode = "403", description = "Perfil administrativo obrigatório.")
    @GetMapping("/admin")
    public ResponseEntity<List<ServiceResponse>> listAll(
            @Parameter(description = "Identificador do administrador.") @RequestHeader("X-User-Id") @Positive Long userId) {
        return ResponseEntity.ok(catalogService.listAll(userId));
    }

    /** Retorna os detalhes e as modalidades sem expor entidades JPA. */
    @Operation(summary = "Consultar detalhes de um serviço",
            description = "Serviços inativos são visíveis apenas ao perfil administrativo informado.")
    @ApiResponse(responseCode = "404", description = "Serviço indisponível.")
    @GetMapping("/{id}")
    public ResponseEntity<ServiceResponse> get(
            @Parameter(description = "Identificador do serviço.") @PathVariable @Positive Long id,
            @RequestHeader(value = "X-User-Id", required = false) @Positive Long userId) {
        return ResponseEntity.ok(catalogService.get(id, userId));
    }

    /** Envia os bytes do DTO com o tipo MIME para o navegador renderizar a foto. */
    @Operation(summary = "Consultar a foto do serviço")
    @ApiResponse(responseCode = "200", description = "Imagem do serviço.", content = {
            @Content(mediaType = "image/jpeg", schema = @Schema(type = "string", format = "binary")),
            @Content(mediaType = "image/png", schema = @Schema(type = "string", format = "binary")),
            @Content(mediaType = "image/webp", schema = @Schema(type = "string", format = "binary"))
    })
    @ApiResponse(responseCode = "404", description = "Serviço ou imagem indisponível.")
    @GetMapping("/{id}/photo")
    public ResponseEntity<ServicePhotoResponse> photo(
            @PathVariable @Positive Long id,
            @RequestHeader(value = "X-User-Id", required = false) @Positive Long userId) {
        ServicePhotoResponse photo = catalogService.getPhoto(id, userId);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(photo.getContentType())).body(photo);
    }

    /** Encaminha os dados validados e o arquivo opcional ao serviço do catálogo. */
    @Operation(summary = "Cadastrar serviço",
            description = "Envie a parte service como JSON e, opcionalmente, a parte foto como imagem.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
                    mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
                    encoding = @Encoding(name = "service", contentType = MediaType.APPLICATION_JSON_VALUE))))
    @ApiResponse(responseCode = "201", description = "Serviço cadastrado.")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ServiceResponse> create(
            @RequestHeader("X-User-Id") @Positive Long userId,
            @Valid @RequestPart("service") ServiceRequest request,
            @Parameter(description = "Foto JPEG, PNG ou WebP de até 5 MB.")
            @RequestPart(value = "foto", required = false) MultipartFile photo) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.create(userId, request, photo));
    }

    /** Substitui os dados do serviço e mantém a imagem anterior quando não é enviado um arquivo. */
    @Operation(summary = "Editar serviço",
            description = "Envie a parte service como JSON. Omitir a parte foto preserva a imagem existente.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
                    mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
                    encoding = @Encoding(name = "service", contentType = MediaType.APPLICATION_JSON_VALUE))))
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ServiceResponse> update(
            @RequestHeader("X-User-Id") @Positive Long userId, @PathVariable @Positive Long id,
            @Valid @RequestPart("service") ServiceRequest request,
            @RequestPart(value = "foto", required = false) MultipartFile photo) {
        return ResponseEntity.ok(catalogService.update(userId, id, request, photo));
    }

    /** Confirma a desativação lógica com status HTTP 204. */
    @Operation(summary = "Desativar serviço")
    @ApiResponse(responseCode = "204", description = "Serviço desativado.")
    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<Void> deactivate(@RequestHeader("X-User-Id") @Positive Long userId,
                                            @PathVariable @Positive Long id) {
        catalogService.deactivate(userId, id);
        return ResponseEntity.noContent().build();
    }
}
