const animeGrid = document.getElementById("anime-grid");
const searchInput = document.getElementById("search-input");
const searchButton = document.getElementById("search-button");

let homeAnime = null;
let latestRequest = 0;

async function loadAnime(title = "") {
    const requestId = ++latestRequest;

    if (!title && homeAnime !== null) {
        displayAnime(homeAnime);
        return;
    }

    const url = title
        ? "/api/anime/search?title=" + encodeURIComponent(title)
        : "/api/anime";

    try {
        const response = await fetch(url);

        if (!response.ok) {
            throw new Error("Failed to load anime: " + response.status);
        }

        const animeList = await response.json();

        if (requestId !== latestRequest) return;

        if (!title) {
            homeAnime = animeList.slice(0, 24);
            displayAnime(homeAnime);
        } else {
            displayAnime(animeList);
        }

    } catch (error) {
        if (requestId !== latestRequest) return;

        console.error(error);
        animeGrid.textContent = "Unable to load anime. Please try again.";
    }
}

function searchAnime(event) {
    event.preventDefault();
    loadAnime(searchInput.value.trim());
}

searchButton.addEventListener("click", searchAnime);

searchInput.addEventListener("keydown", event => {
    if (event.key === "Enter" && !event.isComposing) {
        searchAnime(event);
    }
});

searchInput.addEventListener("input", () => {
    if (!searchInput.value.trim()) {
        loadAnime();
    }
});
async function loadCoverImages(animeList, images) {
    const query = `
        query ($ids: [Int]) {
            Page(page: 1, perPage: 50) {
                media(id_in: $ids, type: ANIME) {
                    id
                    coverImage {
                        large
                    }
                }
            }
        }
    `;

    const ids = animeList.map(anime => anime.animeId);

    for (let i = 0; i < ids.length; i += 50) {
        const batch = ids.slice(i, i + 50);

        try {
            const response = await fetch("https://graphql.anilist.co", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json",
                    "Accept": "application/json"
                },
                body: JSON.stringify({
                    query,
                    variables: { ids: batch }
                })
            });

            if (!response.ok) {
                throw new Error("Failed to load covers: " + response.status);
            }

            const result = await response.json();

            result.data.Page.media.forEach(anime => {
                const image = images.get(anime.id);

                if (image && anime.coverImage?.large) {
                    image.src = anime.coverImage.large;
                }
            });

        } catch (error) {
            console.error(error);
            break;
        }
    }
}

function displayAnime(animeList) {
    animeGrid.innerHTML = "";

    if (animeList.length === 0) {
        animeGrid.textContent = "No anime found.";
        return;
    }

    const images = new Map();

    animeList.forEach(anime => {
        const card = document.createElement("div");
        card.classList.add("anime-card");

        const image = document.createElement("img");
        image.classList.add("anime-cover");
        image.alt = anime.title;
        image.hidden = true;

        image.onload = () => {
            image.hidden = false;
        };

        images.set(anime.animeId, image);

        const title = document.createElement("h4");
        title.textContent = anime.title;

        const genres = document.createElement("p");
        genres.classList.add("genres");
        genres.textContent = anime.genres.join(" • ");

        const synopsis = document.createElement("p");
        synopsis.classList.add("synopsis");
        synopsis.textContent = anime.synopsis;

        card.append(image, title, genres, synopsis);

        animeGrid.appendChild(card);
    });

    loadCoverImages(animeList, images);
}

loadAnime();

