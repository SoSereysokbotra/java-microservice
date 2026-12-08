package dev.khmercraft.common.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PageResponseTest {

    @Test
    void derivesHasNextFromOneBasedPageLimitAndTotal() {
        assertThat(new PageResponse<>(List.of("a", "b"), 1, 2, 3).hasNext()).isTrue();
        assertThat(new PageResponse<>(List.of("c"), 2, 2, 3).hasNext()).isFalse();
    }

    @Test
    void exposesAnImmutableCopyOfItems() {
        List<String> source = new ArrayList<>(List.of("a"));
        PageResponse<String> response = new PageResponse<>(source, 1, 10, 1);
        source.add("b");

        assertThat(response.items()).containsExactly("a");
        assertThatExceptionOfType(UnsupportedOperationException.class)
                .isThrownBy(() -> response.items().add("c"));
    }

    @Test
    void permitsEmptyPageBeyondTheLastResult() {
        assertThat(new PageResponse<>(List.of(), 3, 10, 20).hasNext()).isFalse();
    }

    @Test
    void rejectsInvalidPaginationMetadata() {
        assertThatIllegalArgumentException().isThrownBy(() -> new PageResponse<>(List.of(), 0, 10, 0));
        assertThatIllegalArgumentException().isThrownBy(() -> new PageResponse<>(List.of(), 1, 0, 0));
        assertThatIllegalArgumentException().isThrownBy(() -> new PageResponse<>(List.of(), 1, 10, -1));
        assertThatIllegalArgumentException().isThrownBy(() -> new PageResponse<>(List.of("a", "b"), 1, 1, 2));
        assertThatIllegalArgumentException().isThrownBy(() -> new PageResponse<>(List.of(), 1, 10, 20, false));
    }

    @Test
    void rejectsNullItems() {
        assertThatNullPointerException().isThrownBy(() -> new PageResponse<>(null, 1, 10, 0));
    }
}
