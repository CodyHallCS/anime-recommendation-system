const animeGrid = document.getElementById("anime-grid");
const searchInput = document.getElementById("search-input");
const searchButton = document.getElementById("search-button");
const discoverButton = document.getElementById("discover-button");
const ratingsButton = document.getElementById("ratings-button");
const recommendationsButton = document.getElementById("recommendations-button");
const catalogTitle = document.getElementById("catalog-title");
const hero = document.querySelector(".hero");

let currentPage = "discover";
let animeCatalog = null;
let homeAnime = null;
let latestRequest = 0;
const coverCache = new Map();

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
            animeCatalog = animeList;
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

    currentPage = "discover";
    catalogTitle.textContent = "Explore Anime";

    loadAnime(searchInput.value.trim());
}

searchButton.addEventListener("click", searchAnime);

searchInput.addEventListener("input", () => {
    if (!searchInput.value.trim()) {
        showDiscover();
    }
});

searchInput.addEventListener("keydown", event => {
    if (event.key === "Enter" && !event.isComposing) {
        searchAnime(event);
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

    const ids = [];

    animeList.forEach(anime => {
        const id = anime.animeId;

        if (coverCache.has(id)) {
            images.get(id).src = coverCache.get(id);
        } else {
            ids.push(id);
        }
    });

    if (ids.length === 0) return;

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
                    coverCache.set(anime.id, anime.coverImage.large);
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
        card.dataset.animeId = anime.animeId;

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

        const ratingContainer = document.createElement("div");
        ratingContainer.classList.add("rating-container");

        const ratingSelect = document.createElement("select");
        ratingSelect.classList.add("rating-select");
        ratingSelect.setAttribute("aria-label", "Rate " + anime.title);

        ratingSelect.innerHTML = '<option value="">Score</option>';

        for (let i = 10; i >= 1; i--) {
            const option = document.createElement("option");

            option.value = i;
            option.textContent = i;

            ratingSelect.appendChild(option);
        }

        const rateButton = document.createElement("button");
        rateButton.classList.add("rate-button");
        rateButton.textContent = "Rate";

        const ratingMessage = document.createElement("p");
        ratingMessage.classList.add("rating-message");

        rateButton.addEventListener("click", async () => {
            rateButton.disabled = true;

            try {
                await saveRating(
                    anime.animeId,
                    ratingSelect.value,
                    ratingMessage
                );
            } finally {
                rateButton.disabled = false;
            }
        });
        ratingContainer.append(ratingSelect, rateButton);

        card.append(
            image,
            title,
            genres,
            synopsis,
            ratingContainer,
            ratingMessage
        );

        if (currentPage === "ratings") {
            const removeButton = document.createElement("button");

            removeButton.classList.add("remove-button");
            removeButton.textContent = "Remove Rating";

            removeButton.addEventListener("click", async () => {
                if (rateButton.disabled) return;

                removeButton.disabled = true;
                rateButton.disabled = true;

                try {
                    await deleteRating(
                        anime.animeId,
                        anime.title,
                        ratingMessage
                    );
                } finally {
                    removeButton.disabled = false;
                    rateButton.disabled = false;
                }
            });

            card.appendChild(removeButton);
        }
        const similarButton = document.createElement("button");

        similarButton.classList.add("similar-button");
        similarButton.textContent = "Similar Anime";

        similarButton.addEventListener("click", () => {
            showSimilarAnime(anime.animeId, anime.title);
        });

        card.appendChild(similarButton);
        animeGrid.appendChild(card);
    });

    loadCoverImages(animeList, images);
    updateRatingControls();
}

loadAnime();

const userButton = document.getElementById("user-button");
const userDialog = document.getElementById("user-dialog");
const userSelect = document.getElementById("user-select");
const closeDialog = document.getElementById("close-dialog");
const userMessage = document.getElementById("user-message");

async function loadUsers() {
    try {
        const response = await fetch("/users");

        if (!response.ok) {
            throw new Error("Failed to load users");
        }

        const users = await response.json();

        userSelect.innerHTML =
            '<option value="">Choose a user</option>';

        users.forEach(user => {
            const option = document.createElement("option");

            option.value = user.userId;
            option.textContent = user.username;

            userSelect.appendChild(option);
        });

    } catch (error) {
        console.error(error);
        userMessage.textContent = "Unable to load users.";
    }
}

userButton.addEventListener("click", () => {
    userMessage.textContent = "";
    userDialog.showModal();
    loadUsers();
});

closeDialog.addEventListener("click", () => {
    userDialog.close();
});

const confirmUser = document.getElementById("confirm-user");
const createUser = document.getElementById("create-user");
const usernameInput = document.getElementById("username-input");

let currentUser = null;

try {
    const savedUser = JSON.parse(
        localStorage.getItem("currentUser")
    );

    if (savedUser &&
        Number.isInteger(savedUser.userId) &&
        typeof savedUser.username === "string") {

        currentUser = savedUser;
    }
} catch (error) {
    console.error("Unable to restore user:", error);
}
let userRatings = new Map();

function selectUser(user) {
    currentUser = user;

    localStorage.setItem("currentUser", JSON.stringify(user));

    userButton.textContent = user.username;

    usernameInput.value = "";
    userMessage.textContent = "";

    userDialog.close();
    loadUserRatings();
}

if (currentUser) {
    userButton.textContent = currentUser.username;
}

confirmUser.addEventListener("click", () => {
    if (!userSelect.value) {
        userMessage.textContent = "Please select a user.";
        return;
    }

    const user = {
        userId: Number(userSelect.value),
        username: userSelect.selectedOptions[0].textContent
    };

    selectUser(user);
});

createUser.addEventListener("click", async () => {
    const username = usernameInput.value.trim();

    if (!username) {
        userMessage.textContent = "Please enter a username.";
        return;
    }

    try {
        const response = await fetch("/users", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({ username })
        });

        if (!response.ok) {
            const message = await response.text();
            userMessage.textContent = message;
            return;
        }

        const user = await response.json();

        selectUser(user);

    } catch (error) {
        console.error(error);
        userMessage.textContent = "Unable to create user.";
    }
});
async function saveRating(animeId, score, ratingMessage) {

    if (!currentUser) {
        ratingMessage.style.color = "#f87171";
        ratingMessage.textContent = "Please select a user.";
        return;
    }

    if (!score) {
        ratingMessage.style.color = "#f87171";
        ratingMessage.textContent = "Please select a score.";
        return;
    }

    const userId = currentUser.userId;

    try {
        const response = await fetch(
            `/users/${userId}/ratings/${animeId}`,
            {
                method: "PUT",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    score: Number(score)
                })
            }
        );

        if (!response.ok) {
            throw new Error("Failed to save rating");
        }

        const rating = await response.json();

        if (currentUser?.userId !== userId) return;

        userRatings.set(animeId, rating.score);

        ratingMessage.style.color = "#4ade80";
        ratingMessage.textContent = `Rated ${rating.score}/10`;

    } catch (error) {
        console.error(error);

        if (currentUser?.userId !== userId) return;

        ratingMessage.style.color = "#f87171";
        ratingMessage.textContent = "Unable to save rating.";
    }
}
async function loadUserRatings() {
    const ratingsMap = new Map();
    userRatings = ratingsMap;

    updateRatingControls();

    if (currentPage === "ratings" ||
        currentPage === "recommendations") {
        animeGrid.textContent = "Loading ratings...";
    }

    if (!currentUser) {
        return;
    }

    try {
        const response = await fetch(
            `/users/${currentUser.userId}/ratings`
        );

        if (!response.ok) {
            throw new Error("Failed to load ratings");
        }

        const ratings = await response.json();

        if (userRatings !== ratingsMap) return;

        ratings.forEach(rating => {
            if (!ratingsMap.has(rating.animeId)) {
                ratingsMap.set(rating.animeId, rating.score);
            }
        });

        if (currentPage === "ratings") {
            showMyRatings();
        } else if (currentPage === "recommendations") {
            showRecommendations();
        } else {
            updateRatingControls();
        }

    } catch (error) {
        console.error(error);

        if ((currentPage === "ratings" ||
                currentPage === "recommendations") &&
            userRatings === ratingsMap) {

            animeGrid.textContent = "Unable to load ratings.";
        }
    }
}

function updateRatingControls() {
    document.querySelectorAll(".anime-card").forEach(card => {
        const animeId = Number(card.dataset.animeId);

        const select = card.querySelector(".rating-select");
        const message = card.querySelector(".rating-message");

        if (userRatings.has(animeId)) {
            const score = userRatings.get(animeId);

            select.value = score;
            message.style.color = "#4ade80";
            message.textContent = `Rated ${score}/10`;
        } else {
            select.value = "";
            message.textContent = "";
        }
    });
}
loadUserRatings();

function setActivePage(button) {
    discoverButton.classList.remove("active");
    ratingsButton.classList.remove("active");
    recommendationsButton.classList.remove("active");

    button.classList.add("active");
}

function showDiscover() {
    currentPage = "discover";

    setActivePage(discoverButton);

    hero.style.display = "";
    catalogTitle.textContent = "Explore Anime";
    searchInput.value = "";

    loadAnime();
}

async function showMyRatings() {
    currentPage = "ratings";

    const requestId = ++latestRequest;

    setActivePage(ratingsButton);

    hero.style.display = "none";
    catalogTitle.textContent = "My Ratings";

    if (!currentUser) {
        animeGrid.textContent = "Please select a user.";
        return;
    }

    animeGrid.textContent = "Loading ratings...";

    try {
        if (!animeCatalog) {
            const response = await fetch("/api/anime");

            if (!response.ok) {
                throw new Error("Failed to load catalog");
            }

            animeCatalog = await response.json();
        }

        if (requestId !== latestRequest) return;

        const ratedAnime = animeCatalog.filter(anime =>
            userRatings.has(anime.animeId)
        );

        ratedAnime.sort((a, b) =>
            userRatings.get(b.animeId) -
            userRatings.get(a.animeId)
        );

        catalogTitle.textContent =
            `My Ratings (${ratedAnime.length})`;

        if (ratedAnime.length === 0) {
            animeGrid.textContent =
                "You haven't rated any anime yet.";
            return;
        }

        displayAnime(ratedAnime);

    } catch (error) {
        console.error(error);

        if (requestId === latestRequest) {
            animeGrid.textContent = "Unable to load rated anime.";
        }
    }
}

discoverButton.addEventListener("click", showDiscover);

ratingsButton.addEventListener("click", showMyRatings);

async function deleteRating(animeId, animeTitle, ratingMessage) {
    if (!currentUser) return;

    const confirmed = confirm(
        `Remove your rating for ${animeTitle}?`
    );

    if (!confirmed) return;

    const userId = currentUser.userId;
    const ratingsMap = userRatings;

    try {
        const response = await fetch(
            `/users/${userId}/ratings/${animeId}`,
            {
                method: "DELETE"
            }
        );

        if (!response.ok) {
            throw new Error("Failed to delete rating");
        }

        if (userRatings !== ratingsMap) return;

        userRatings.delete(animeId);

        if (currentPage === "ratings") {
            showMyRatings();
        } else {
            updateRatingControls();
        }

    } catch (error) {
        console.error(error);

        ratingMessage.style.color = "#f87171";
        ratingMessage.textContent = "Unable to remove rating.";
    }
}

async function showRecommendations() {
    currentPage = "recommendations";

    const requestId = ++latestRequest;
    const ratingsMap = userRatings;

    setActivePage(recommendationsButton);

    hero.style.display = "none";
    catalogTitle.textContent = "Recommended For You";

    if (!currentUser) {
        animeGrid.textContent = "Please select a user.";
        return;
    }

    if (userRatings.size === 0) {
        animeGrid.textContent =
            "Rate some anime to receive personalized recommendations.";
        return;
    }

    animeGrid.textContent = "Generating recommendations...";

    const ratings = [];

    userRatings.forEach((score, animeId) => {
        ratings.push({
            animeId: animeId,
            score: score
        });
    });

    try {
        const response = await fetch(
            "/api/recommendations?topN=10",
            {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({ ratings })
            }
        );

        if (!response.ok) {
            throw new Error("Failed to generate recommendations");
        }

        const results = await response.json();

        if (requestId !== latestRequest ||
            ratingsMap !== userRatings) {
            return;
        }

        const recommendedAnime = results.map(result =>
            result.anime
        );

        if (recommendedAnime.length === 0) {
            animeGrid.textContent =
                "No recommendations available.";
            return;
        }

        displayAnime(recommendedAnime);

    } catch (error) {
        console.error(error);

        if (requestId === latestRequest &&
            ratingsMap === userRatings) {
            animeGrid.textContent =
                "Unable to generate recommendations.";
        }
    }
}

recommendationsButton.addEventListener(
    "click",
    showRecommendations
);

async function showSimilarAnime(animeId, animeTitle) {
    currentPage = "similar";

    const requestId = ++latestRequest;

    setActivePage(discoverButton);

    hero.style.display = "";

    catalogTitle.textContent = `Similar to ${animeTitle}`;

    animeGrid.textContent = "Finding similar anime...";

    try {
        const response = await fetch(
            `/api/anime/${animeId}/similar?topN=10`
        );

        if (!response.ok) {
            throw new Error("Failed to load similar anime");
        }

        const results = await response.json();

        if (requestId !== latestRequest) return;

        const similarAnime = results.map(result =>
            result.anime
        );

        if (similarAnime.length === 0) {
            animeGrid.textContent = "No similar anime found.";
            return;
        }

        displayAnime(similarAnime);

        catalogTitle.scrollIntoView({
            behavior: "smooth"
        });

    } catch (error) {
        console.error(error);

        if (requestId === latestRequest) {
            animeGrid.textContent =
                "Unable to load similar anime.";
        }
    }
}