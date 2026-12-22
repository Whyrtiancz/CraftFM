package fr.gueffier.craftfm.source.radio;

public record RadioStation(
        String name,
        String streamUrl,
        String genre,
        String iconUrl
) {}
