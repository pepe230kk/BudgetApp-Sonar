package pk.ni.pasir_kacprzak_krzysztof.exception;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import jakarta.validation.ConstraintViolationException;
import org.jspecify.annotations.NonNull;
import org.springframework.graphql.execution.DataFetcherExceptionResolver;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class GraphQLExceptionHandler implements DataFetcherExceptionResolver {

    @Override
    public @NonNull Mono<List<GraphQLError>> resolveException(
            @NonNull Throwable ex, @NonNull DataFetchingEnvironment env) {

        // Jeśli to jest błąd walidacji (np. za krótka nazwa, ujemna kwota) [cite: 344]
        if (ex instanceof ConstraintViolationException validationEx) {
            List<GraphQLError> errors = validationEx.getConstraintViolations().stream()
                    .map(violation -> GraphqlErrorBuilder.newError(env)
                            .message("Błąd walidacji: " + violation.getMessage()) // [cite: 347]
                            .build())
                    .collect(Collectors.toList());
            return Mono.just(errors); // Zwraca czytelną listę błędów [cite: 350]
        }

        // Jeśli to jakikolwiek inny nieznany błąd [cite: 352-353]
        GraphQLError error = GraphqlErrorBuilder.newError(env)
                .message("Wystąpił błąd: " + ex.getMessage()) // [cite: 354-355]
                .build();
        return Mono.just(List.of(error)); // [cite: 356]
    }
}