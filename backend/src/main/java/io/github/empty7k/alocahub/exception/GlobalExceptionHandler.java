package io.github.empty7k.alocahub.exception;

import lombok.extern.slf4j.Slf4j;
import io.github.empty7k.alocahub.security.CorrelationIdFilter;
import org.slf4j.MDC;
import org.springframework.ai.model.tool.ToolCallLimitExceededException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private ResponseEntity<ProblemDetail> criarProblemDetail(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setProperty("timestamp", OffsetDateTime.now());
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        if (correlationId != null && !correlationId.isBlank()) {
            problem.setProperty(CorrelationIdFilter.MDC_KEY, correlationId);
        }
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> tratarValidacao(MethodArgumentNotValidException ex) {
        List<Map<String, String>> erros = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .sorted(Comparator
                        .comparing(FieldError::getField)
                        .thenComparing(e -> Objects.requireNonNullElse(e.getDefaultMessage(), "")))
                .map(error -> {
                    Map<String, String> item = new LinkedHashMap<>();
                    item.put("campo", error.getField());
                    item.put("mensagem", Objects.requireNonNullElse(
                            error.getDefaultMessage(),
                            "Valor inválido."
                    ));
                    return item;
                })
                .toList();

        log.warn("Falha de validação: {} campo(s) inválido(s)", erros.size());

        ResponseEntity<ProblemDetail> response = criarProblemDetail(
                HttpStatus.BAD_REQUEST,
                "Erro de validação",
                "Um ou mais campos estão inválidos."
        );
        if (response.getBody() != null) {
            response.getBody().setProperty("errors", erros);
        }
        return response;
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ProblemDetail> tratarValidacaoMetodo(HandlerMethodValidationException ex) {
        String detail = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream())
                .map(error -> error.getDefaultMessage())
                .filter(Objects::nonNull)
                .findFirst()
                .orElse("Um ou mais parâmetros informados são inválidos.");

        log.warn("Parâmetro inválido na requisição: {}", detail);

        return criarProblemDetail(HttpStatus.BAD_REQUEST, "Parâmetro inválido", detail);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemDetail> tratarTipoParametroInvalido(MethodArgumentTypeMismatchException ex) {
        log.warn("Tipo de parâmetro inválido na requisição: {}", ex.getName());

        return criarProblemDetail(
                HttpStatus.BAD_REQUEST,
                "Parâmetro inválido",
                "Um ou mais parâmetros informados são inválidos."
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> tratarRequisicaoInvalida(HttpMessageNotReadableException ex) {
        log.warn("Requisição com corpo inválido");

        return criarProblemDetail(
                HttpStatus.BAD_REQUEST,
                "Requisição inválida",
                "O corpo da requisição é inválido."
        );
    }

    @ExceptionHandler(RequisicaoInvalidaException.class)
    public ResponseEntity<ProblemDetail> tratarRequisicaoInvalidaRegra(RequisicaoInvalidaException ex) {
        log.warn("Requisição inválida: {}", ex.getMessage());

        return criarProblemDetail(HttpStatus.BAD_REQUEST, "Requisição inválida", ex.getMessage());
    }

    @ExceptionHandler({
            MissingServletRequestPartException.class,
            MissingServletRequestParameterException.class
    })
    public ResponseEntity<ProblemDetail> tratarParametroAusente(Exception ex) {
        log.warn("Parâmetro ou arquivo obrigatório ausente: {}", ex.getMessage());

        return criarProblemDetail(
                HttpStatus.BAD_REQUEST,
                "Requisição inválida",
                "Parâmetro ou arquivo obrigatório não informado."
        );
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ProblemDetail> tratarUploadExcedido(MaxUploadSizeExceededException ex) {
        log.warn("Upload excede o tamanho máximo permitido");

        return criarProblemDetail(
                HttpStatus.CONTENT_TOO_LARGE,
                "Arquivo excede o limite permitido",
                "O tamanho do arquivo enviado excede o limite máximo permitido."
        );
    }

    @ExceptionHandler(AutenticacaoException.class)
    public ResponseEntity<ProblemDetail> tratarAutenticacao(AutenticacaoException ex) {
        log.warn("Falha de autenticação: {}", ex.getMessage());

        return criarProblemDetail(HttpStatus.UNAUTHORIZED, "Não autenticado", ex.getMessage());
    }

    @ExceptionHandler({AcessoNegadoException.class, AccessDeniedException.class})
    public ResponseEntity<ProblemDetail> tratarAcessoNegado(RuntimeException ex) {
        String mensagem = ex instanceof AcessoNegadoException
                ? ex.getMessage()
                : "Você não tem permissão para acessar este recurso.";
        log.warn("Acesso negado: {}", mensagem);

        return criarProblemDetail(HttpStatus.FORBIDDEN, "Acesso negado", mensagem);
    }

    @ExceptionHandler({RecursoNaoEncontradoException.class, NoResourceFoundException.class})
    public ResponseEntity<ProblemDetail> tratarRecursoNaoEncontrado(Exception ex) {
        String mensagem = ex instanceof RecursoNaoEncontradoException
                ? ex.getMessage()
                : "Recurso não encontrado.";
        log.warn("Recurso não encontrado: {}", mensagem);

        return criarProblemDetail(HttpStatus.NOT_FOUND, "Recurso não encontrado", mensagem);
    }

    @ExceptionHandler(RecursoJaExisteException.class)
    public ResponseEntity<ProblemDetail> tratarRecursoJaExiste(RecursoJaExisteException ex) {
        log.warn("Conflito de recurso: {}", ex.getMessage());

        return criarProblemDetail(HttpStatus.CONFLICT, "Conflito de recurso", ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> tratarConflitoDeIntegridade(DataIntegrityViolationException ex) {
        log.warn("Violação da integridade dos dados: {}", ex.getMostSpecificCause().getMessage());

        return criarProblemDetail(
                HttpStatus.CONFLICT,
                "Conflito de integridade",
                "A operação viola uma restrição de integridade dos dados."
        );
    }

    @ExceptionHandler(ToolCallLimitExceededException.class)
    public ResponseEntity<ProblemDetail> tratarLimiteFerramentasExcedido(ToolCallLimitExceededException ex) {
        log.warn("Limite de chamadas de ferramentas excedido: tool={} limite={}", ex.getToolName(), ex.getLimit());

        return criarProblemDetail(
                HttpStatus.TOO_MANY_REQUESTS,
                "Limite de ferramentas excedido",
                "O assistente atingiu o limite máximo de chamadas de ferramentas permitido para esta consulta."
        );
    }

    @ExceptionHandler(ServicoIndisponivelException.class)
    public ResponseEntity<ProblemDetail> tratarServicoIndisponivel(ServicoIndisponivelException ex) {
        log.warn("Serviço temporariamente indisponível: {}", ex.getMessage());

        return criarProblemDetail(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Serviço indisponível",
                ex.getMessage()
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> tratarErroInterno(Exception ex) {
        log.error("Erro inesperado na aplicação: {}", ex.getMessage(), ex);

        return criarProblemDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Erro interno do servidor",
                "Ocorreu um erro interno inesperado."
        );
    }
}
