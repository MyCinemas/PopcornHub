const { addonBuilder } = require("stremio-addon-sdk");
const fetch = require("node-fetch");

const builder = new addonBuilder({
    id: "com.popcornhub.rpdb",
    version: "1.0.0",
    name: "RatingPosterDB Metadata",
    description: "Provides posters and artwork for PopcornHub",
    resources: ["catalog", "meta"],
    types: ["movie", "series"],
    catalogs: [
        { type: "movie", id: "rpdb-movies", name: "RPDB Movies" },
        { type: "series", id: "rpdb-series", name: "RPDB Series" }
    ]
});

// RPDB API (free, no key)
const RPDB = "https://ratingposterdb.com/api/v1/title/";

builder.defineCatalogHandler(async ({ type }) => {
    const imdbIds = [
        "tt4154796",
        "tt7286456",
        "tt10872600",
        "tt1877830"
    ];

    const items = await Promise.all(
        imdbIds.map(async (id) => {
            const res = await fetch(RPDB + id);
            const data = await res.json();

            return {
                id,
                type,
                name: data.title,
                poster: data.poster,
                background: data.backdrop,
                year: data.year
            };
        })
    );

    return { metas: items };
});

builder.defineMetaHandler(async ({ id }) => {
    const res = await fetch(RPDB + id);
    const data = await res.json();

    return {
        meta: {
            id,
            type: data.type,
            name: data.title,
            poster: data.poster,
            background: data.backdrop,
            year: data.year,
            description: data.plot
        }
    };
});

module.exports = builder.getInterface();
