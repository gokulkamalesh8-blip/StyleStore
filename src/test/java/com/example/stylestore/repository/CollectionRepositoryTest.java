package com.example.stylestore.repository;

import com.example.stylestore.entity.Collection;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class CollectionRepositoryTest {

    @Autowired
    private CollectionRepository collectionRepository;

    @Test
    void savesCollectionAndReadsBackBySlug() {
        Collection collection = new Collection();
        collection.setName("Winter Essentials");
        collection.setSlug("winter-essentials");
        collection.setDescription("Curated cold-weather pieces");
        collection.setActive(true);

        collectionRepository.save(collection);

        Optional<Collection> found = collectionRepository.findBySlug("winter-essentials");
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Winter Essentials");
    }
}
