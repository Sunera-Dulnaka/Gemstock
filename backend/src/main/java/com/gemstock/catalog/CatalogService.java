package com.gemstock.catalog;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gemstock.catalog.Catalog.Country;
import com.gemstock.catalog.Catalog.Gem;

@Service
public class CatalogService {

    private final Catalog catalog;
    private final Map<String, Gem> gemsById;
    private final Map<String, Country> countriesByCode;

    public CatalogService(ObjectMapper mapper) {
        try (InputStream gems = new ClassPathResource("catalog/gem-catalog.json").getInputStream();
             InputStream countries = new ClassPathResource("catalog/countries.json").getInputStream()) {
            JsonNode root = mapper.readTree(gems);
            List<Country> countryList = mapper.readValue(countries, new TypeReference<>() {});
            this.catalog = new Catalog(
                    mapper.convertValue(root.get("gems"), new TypeReference<>() {}),
                    mapper.convertValue(root.get("shapes"), new TypeReference<>() {}),
                    mapper.convertValue(root.get("clarities"), new TypeReference<>() {}),
                    mapper.convertValue(root.get("treatments"), new TypeReference<>() {}),
                    mapper.convertValue(root.get("labs"), new TypeReference<>() {}),
                    mapper.convertValue(root.get("topOrigins"), new TypeReference<>() {}),
                    mapper.convertValue(root.get("currencies"), new TypeReference<>() {}),
                    countryList);
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not load gem catalog", ex);
        }
        this.gemsById = catalog.gems().stream().collect(Collectors.toUnmodifiableMap(Gem::id, Function.identity()));
        this.countriesByCode = catalog.countries().stream()
                .collect(Collectors.toUnmodifiableMap(Country::code, Function.identity()));
    }

    public Catalog catalog() {
        return catalog;
    }

    public Optional<Gem> gem(String id) {
        return Optional.ofNullable(id).map(gemsById::get);
    }

    public Optional<Country> country(String code) {
        return Optional.ofNullable(code).map(countriesByCode::get);
    }

    public boolean isCountry(String code) {
        return code != null && countriesByCode.containsKey(code);
    }
}
