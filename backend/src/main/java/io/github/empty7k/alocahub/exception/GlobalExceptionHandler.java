
package io.github.empty7k.alocahub.exception;

import io.github.empty7k.alocahub.dto.response.ErrorResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.OffsetDateTime;
import java.util.Objects;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Cria a resposta de erro com o código HTTP, descrição,
     * mensagem e a data e hora da ocorrência.
     */
    private ResponseEntity<ErrorResponseDTO> criarResposta(HttpStatus status, String mensagem) {

        ErrorResponseDTO erro = new ErrorResponseDTO(
                status.value(),
                status.getReasonPhrase(),
                mensagem,
                OffsetDateTime.now()
        );

        return ResponseEntity.status(status).body(erro);
    }

    /**
     * Trata erros de validação dos campos recebidos na requisição,
     * identificados pelas anotações do Bean Validation, acionadas pelo @Valid.
     * Recupera o primeiro erro encontrado e utiliza sua mensagem como resposta.
     * Caso não exista uma mensagem ou nenhum erro seja encontrado,
     * utiliza uma mensagem padrão.
     * Registra a ocorrência no log como WARN.
     * Retorna 400 Bad Request
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> tratarValidacao(MethodArgumentNotValidException ex) {

        String mensagem = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .findFirst()
                .map(error -> Objects.requireNonNullElse(
                        error.getDefaultMessage(),
                        "Existe um campo inválido na requisição."
                ))
                .orElse("Existe um campo inválido na requisição.");

        log.warn("Falha de validação: {}", mensagem);

        return criarResposta(HttpStatus.BAD_REQUEST, mensagem);
    }

    // Retorna 400 Bad Request
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDTO> tratarRequisicaoInvalida(HttpMessageNotReadableException ex) {

        log.warn("Requisição com corpo inválido");

        return criarResposta(
                HttpStatus.BAD_REQUEST,
                "O corpo da requisição é inválido."
        );
    }

    // Retorna 401 Unauthorized
    @ExceptionHandler(AutenticacaoException.class)
    public ResponseEntity<ErrorResponseDTO> tratarAutenticacao(AutenticacaoException ex) {

        log.warn("Falha de autenticação: {}", ex.getMessage());

        return criarResposta(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    // Retorna 403 Forbidden
    @ExceptionHandler(AcessoNegadoException.class)
    public ResponseEntity<ErrorResponseDTO> tratarAcessoNegado(AcessoNegadoException ex) {

        log.warn("Acesso negado: {}", ex.getMessage());

        return criarResposta(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    // Retorna 404 Not Found
    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErrorResponseDTO> tratarRecursoNaoEncontrado(RecursoNaoEncontradoException ex) {

        log.warn("Recurso não encontrado: {}", ex.getMessage());

        return criarResposta(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    // Retorna 409 Conflict
    @ExceptionHandler(RecursoJaExisteException.class)
    public ResponseEntity<ErrorResponseDTO> tratarRecursoJaExiste(RecursoJaExisteException ex) {

        log.warn("Conflito de recurso: {}", ex.getMessage());

        return criarResposta(HttpStatus.CONFLICT, ex.getMessage());
    }

    /**
     * Trata exceções inesperadas, registra os detalhes no log interno
     * como ERROR, incluindo o stack trace, sem expor informações internas
     * na resposta enviada ao cliente.
     * Retorna 500 Internal Server Error
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> tratarErroInterno(Exception ex) {

        log.error("Erro inesperado na aplicação: {}", ex.getMessage(), ex);

        return criarResposta(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocorreu um erro interno inesperado."
        );
    }

    // Retorna 409 Conflict
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponseDTO> tratarConflitoDeIntegridade(DataIntegrityViolationException ex) {

        log.warn("Violação da integridade dos dados: {}", ex.getMessage());

        return criarResposta(
                HttpStatus.CONFLICT,
                "A operação viola uma restrição de integridade dos dados."
        );
    }

    // Retorna 400 Bad Request
    @ExceptionHandler({
            MethodArgumentTypeMismatchException.class,
            HandlerMethodValidationException.class
    })
    public ResponseEntity<ErrorResponseDTO> tratarParametroInvalido(Exception ex) {

        log.warn("Parâmetro inválido na requisição: {}", ex.getMessage());

        return criarResposta(
                HttpStatus.BAD_REQUEST,
                "Um ou mais parâmetros informados são inválidos."
        );
    }
}
