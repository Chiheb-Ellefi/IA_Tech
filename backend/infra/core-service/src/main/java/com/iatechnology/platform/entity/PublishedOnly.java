package com.iatechnology.platform.entity;

import com.fasterxml.jackson.databind.util.StdConverter;

import java.util.Set;
import java.util.stream.Collectors;

/** Les fiches chercheur et axe sont publiques : leur JSON ne contient que les publications publiées. */
public class PublishedOnly extends StdConverter<Set<Publication>, Set<Publication>> {

    @Override
    public Set<Publication> convert(Set<Publication> publications) {
        return publications.stream().filter(Publication::estPubliee).collect(Collectors.toSet());
    }
}
