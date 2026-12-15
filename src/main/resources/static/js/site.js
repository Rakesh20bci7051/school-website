(() => {
  const header = document.querySelector(".site-header");
  if (header) {
    const updateHeader = () => {
      header.classList.toggle("is-scrolled", window.scrollY > 12);
    };

    updateHeader();
    window.addEventListener("scroll", updateHeader, { passive: true });
  }

  const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  const hoverDevice = window.matchMedia("(hover: hover) and (pointer: fine)").matches;
  const artwork = document.querySelector(".hero-illustration");

  const contactToast = document.querySelector("[data-contact-toast]");
  if (contactToast) {
    const toastMessage = contactToast.querySelector("[data-contact-toast-message]");
    let toastTimer = null;
    let hideTimer = null;

    const showContactToast = (message, isError = false) => {
      if (toastTimer !== null) window.clearTimeout(toastTimer);
      if (hideTimer !== null) window.clearTimeout(hideTimer);
      toastMessage.textContent = message;
      contactToast.classList.toggle("is-error", isError);
      contactToast.hidden = false;
      window.requestAnimationFrame(() => contactToast.classList.add("is-visible"));
      toastTimer = window.setTimeout(() => {
        contactToast.classList.remove("is-visible");
        hideTimer = window.setTimeout(() => {
          contactToast.hidden = true;
          hideTimer = null;
        }, 220);
        toastTimer = null;
      }, 2800);
    };

    document.querySelectorAll("[data-copy-value]").forEach(button => {
      button.addEventListener("click", async () => {
        const label = button.dataset.copyLabel;
        try {
          if (!navigator.clipboard?.writeText) throw new Error("Clipboard access is unavailable.");
          await navigator.clipboard.writeText(button.dataset.copyValue);
          showContactToast(`${label} copied to clipboard.`);
        } catch {
          showContactToast(`Couldn't copy the ${label}. Please select and copy it manually.`, true);
        }
      });
    });
  }

  document.querySelectorAll("[data-campus-background]").forEach(slideshow => {
    const slides = Array.from(slideshow.querySelectorAll(".campus-background-image"));
    const toggle = slideshow.parentElement.querySelector("[data-campus-background-toggle]");
    if (slides.length < 2 || !toggle) return;

    let activeIndex = 0;
    let timer = null;
    let userPaused = reducedMotion;
    let inViewport = !("IntersectionObserver" in window);

    const showSlide = index => {
      activeIndex = (index + slides.length) % slides.length;
      slides.forEach((slide, slideIndex) => {
        const active = slideIndex === activeIndex;
        slide.classList.toggle("is-active", active);
        slide.setAttribute("aria-hidden", String(!active));
      });
    };

    const stop = () => {
      if (timer !== null) {
        window.clearInterval(timer);
        timer = null;
      }
    };

    const syncPlayback = () => {
      toggle.textContent = userPaused ? "Play photos" : "Pause photos";
      toggle.setAttribute("aria-label", userPaused
        ? "Play campus photo slideshow"
        : "Pause campus photo slideshow");
      if (userPaused || !inViewport || document.hidden) {
        stop();
        return;
      }
      if (timer === null) timer = window.setInterval(() => showSlide(activeIndex + 1), 8000);
    };

    toggle.addEventListener("click", () => {
      userPaused = !userPaused;
      syncPlayback();
    });
    document.addEventListener("visibilitychange", syncPlayback);

    if ("IntersectionObserver" in window) {
      const observer = new IntersectionObserver(entries => {
        const visible = entries[0].isIntersecting;
        if (inViewport === visible) return;
        inViewport = visible;
        syncPlayback();
      });
      observer.observe(slideshow);
    }

    showSlide(0);
    syncPlayback();
  });

  if (!reducedMotion && hoverDevice && artwork) {
    artwork.addEventListener("pointermove", event => {
      if (event.pointerType !== "mouse") return;

      const bounds = artwork.getBoundingClientRect();
      const x = (event.clientX - bounds.left) / bounds.width - 0.5;
      const y = (event.clientY - bounds.top) / bounds.height - 0.5;

      artwork.style.setProperty("--tilt-x", `${-y * 8}deg`);
      artwork.style.setProperty("--tilt-y", `${x * 10}deg`);
    });

    artwork.addEventListener("pointerleave", () => {
      artwork.style.setProperty("--tilt-x", "0deg");
      artwork.style.setProperty("--tilt-y", "0deg");
    });
  }

  if (!reducedMotion && "IntersectionObserver" in window) {
    const revealTargets = new Set([
      ...document.querySelectorAll(".hero-copy, .hero-side, .site-footer .footer-main > *")
    ]);

    document.querySelectorAll(".site-main").forEach(main => {
      Array.from(main.children).forEach(section => {
        const targets = section.classList.contains("row") ? Array.from(section.children) : [section];
        targets.forEach(target => revealTargets.add(target));
      });
    });

    const observer = new IntersectionObserver(entries => {
      entries.forEach(entry => {
        if (!entry.isIntersecting) return;
        entry.target.classList.add("is-visible");
        observer.unobserve(entry.target);
      });
    }, { threshold: 0.14, rootMargin: "0px 0px -32px 0px" });

    Array.from(revealTargets).forEach((element, index) => {
      element.classList.add("reveal-on-scroll");
      element.style.setProperty("--reveal-delay", `${(index % 3) * 90}ms`);
      observer.observe(element);
    });
  }

  document.querySelectorAll("[data-horizontal-carousel]").forEach(carousel => {
    const section = carousel.closest(".campus-life-section");
    const previous = section?.querySelector("[data-carousel-prev]");
    const next = section?.querySelector("[data-carousel-next]");
    const progress = section?.querySelector(".carousel-progress > span");
    const status = section?.querySelector("[data-carousel-status]");
    const slides = Array.from(carousel.querySelectorAll("[data-carousel-item]"));
    let announcedIndex = -1;

    const slideStep = () => {
      const gap = Number.parseFloat(getComputedStyle(carousel).columnGap) || 0;
      return (slides[0]?.getBoundingClientRect().width ?? carousel.clientWidth * 0.8) + gap;
    };

    const updateCarousel = () => {
      const maxScroll = Math.max(0, carousel.scrollWidth - carousel.clientWidth);
      previous.disabled = carousel.scrollLeft <= 1;
      next.disabled = maxScroll <= 1 || carousel.scrollLeft >= maxScroll - 1;
      progress.style.transform = `scaleX(${maxScroll ? carousel.scrollLeft / maxScroll : 1})`;

      const currentIndex = Math.min(slides.length, Math.max(1, Math.round(carousel.scrollLeft / slideStep()) + 1));
      if (currentIndex !== announcedIndex) {
        status.textContent = `Album ${currentIndex} of ${slides.length}`;
        announcedIndex = currentIndex;
      }
    };

    previous.addEventListener("click", () => {
      carousel.scrollBy({ left: -slideStep(), behavior: reducedMotion ? "auto" : "smooth" });
    });
    next.addEventListener("click", () => {
      carousel.scrollBy({ left: slideStep(), behavior: reducedMotion ? "auto" : "smooth" });
    });
    carousel.addEventListener("scroll", updateCarousel, { passive: true });
    carousel.addEventListener("keydown", event => {
      if (event.key !== "ArrowLeft" && event.key !== "ArrowRight") return;
      event.preventDefault();
      carousel.scrollBy({
        left: event.key === "ArrowRight" ? slideStep() : -slideStep(),
        behavior: reducedMotion ? "auto" : "smooth"
      });
    });
    window.addEventListener("resize", updateCarousel, { passive: true });
    updateCarousel();
  });

  document.querySelectorAll("[data-facility-slideshow]").forEach(slideshow => {
    const slides = Array.from(slideshow.querySelectorAll(".facility-slide"));
    const indicators = Array.from(slideshow.querySelectorAll("[data-facility-slide-to]"));
    const previous = slideshow.querySelector("[data-facility-previous]");
    const next = slideshow.querySelector("[data-facility-next]");
    const toggle = slideshow.querySelector("[data-facility-toggle]");
    const status = slideshow.querySelector("[data-facility-status]");
    if (slides.length < 2) return;

    slideshow.classList.add("is-ready");
    let activeIndex = 0;
    let timer = null;
    let userPaused = reducedMotion;
    let inViewport = !("IntersectionObserver" in window);

    const showSlide = (index, announce = true) => {
      activeIndex = (index + slides.length) % slides.length;
      slides.forEach((slide, slideIndex) => {
        const active = slideIndex === activeIndex;
        slide.classList.toggle("is-active", active);
        slide.setAttribute("aria-hidden", String(!active));
      });
      indicators.forEach((indicator, slideIndex) => {
        const active = slideIndex === activeIndex;
        indicator.classList.toggle("is-active", active);
        indicator.setAttribute("aria-pressed", String(active));
      });
      status.textContent = `Photo ${activeIndex + 1} of ${slides.length}`;
      status.setAttribute("aria-live", announce ? "polite" : "off");
    };

    const stop = () => {
      if (timer !== null) {
        window.clearInterval(timer);
        timer = null;
      }
    };

    const start = () => {
      if (userPaused || !inViewport || document.hidden || timer !== null) return;
      timer = window.setInterval(() => showSlide(activeIndex + 1, false), 5200);
    };

    const syncPlayback = () => {
      toggle.textContent = userPaused ? "Play" : "Pause";
      toggle.setAttribute("aria-label", userPaused ? "Play slideshow" : "Pause slideshow");
      if (userPaused || !inViewport || document.hidden) stop();
      else start();
    };

    previous.addEventListener("click", () => showSlide(activeIndex - 1));
    next.addEventListener("click", () => showSlide(activeIndex + 1));
    indicators.forEach((indicator, index) => {
      indicator.addEventListener("click", () => showSlide(index));
    });
    toggle.addEventListener("click", () => {
      userPaused = !userPaused;
      syncPlayback();
    });
    slideshow.addEventListener("keydown", event => {
      if (event.key === "ArrowLeft") {
        event.preventDefault();
        showSlide(activeIndex - 1);
      } else if (event.key === "ArrowRight") {
        event.preventDefault();
        showSlide(activeIndex + 1);
      }
    });
    document.addEventListener("visibilitychange", syncPlayback);

    if ("IntersectionObserver" in window) {
      const observer = new IntersectionObserver(entries => {
        const visible = entries[0].isIntersecting;
        if (inViewport === visible) return;
        inViewport = visible;
        syncPlayback();
      });
      observer.observe(slideshow);
    }

    showSlide(0, false);
    syncPlayback();
  });

  document.querySelectorAll("[data-leadership-slideshow]").forEach(slideshow => {
    const slides = Array.from(slideshow.querySelectorAll("[data-leadership-slide]"));
    const indicators = Array.from(slideshow.querySelectorAll("[data-leadership-slide-to]"));
    const previous = slideshow.querySelector("[data-leadership-previous]");
    const next = slideshow.querySelector("[data-leadership-next]");
    const toggle = slideshow.querySelector("[data-leadership-toggle]");
    const status = slideshow.querySelector("[data-leadership-status]");
    if (slides.length < 2) return;

    slideshow.classList.add("is-ready");
    let activeIndex = 0;
    let timer = null;
    let userPaused = reducedMotion;
    let inViewport = !("IntersectionObserver" in window);

    const showSlide = (index, announce = true) => {
      activeIndex = (index + slides.length) % slides.length;
      slides.forEach((slide, slideIndex) => {
        const active = slideIndex === activeIndex;
        slide.classList.toggle("is-active", active);
        slide.setAttribute("aria-hidden", String(!active));
      });
      indicators.forEach((indicator, slideIndex) => {
        const active = slideIndex === activeIndex;
        indicator.classList.toggle("is-active", active);
        indicator.setAttribute("aria-pressed", String(active));
      });
      status.textContent = `Message ${activeIndex + 1} of ${slides.length}`;
      status.setAttribute("aria-live", announce ? "polite" : "off");
    };

    const stop = () => {
      if (timer !== null) {
        window.clearInterval(timer);
        timer = null;
      }
    };

    const start = () => {
      if (userPaused || !inViewport || document.hidden || timer !== null) return;
      timer = window.setInterval(() => showSlide(activeIndex + 1, false), 6500);
    };

    const syncPlayback = () => {
      toggle.textContent = userPaused ? "Play" : "Pause";
      toggle.setAttribute("aria-label", userPaused ? "Play leadership slideshow" : "Pause leadership slideshow");
      if (userPaused || !inViewport || document.hidden) stop();
      else start();
    };

    previous.addEventListener("click", () => showSlide(activeIndex - 1));
    next.addEventListener("click", () => showSlide(activeIndex + 1));
    indicators.forEach((indicator, index) => {
      indicator.addEventListener("click", () => showSlide(index));
    });
    toggle.addEventListener("click", () => {
      userPaused = !userPaused;
      syncPlayback();
    });
    slideshow.addEventListener("keydown", event => {
      if (event.key === "ArrowLeft") {
        event.preventDefault();
        showSlide(activeIndex - 1);
      } else if (event.key === "ArrowRight") {
        event.preventDefault();
        showSlide(activeIndex + 1);
      }
    });
    document.addEventListener("visibilitychange", syncPlayback);

    if ("IntersectionObserver" in window) {
      const observer = new IntersectionObserver(entries => {
        const visible = entries[0].isIntersecting;
        if (inViewport === visible) return;
        inViewport = visible;
        syncPlayback();
      });
      observer.observe(slideshow);
    }

    showSlide(0, false);
    syncPlayback();
  });

  const photoLinks = Array.from(document.querySelectorAll(".gallery-lightbox"));
  if (!photoLinks.length) return;

  const viewer = document.createElement("div");
  viewer.className = "photo-viewer";
  viewer.setAttribute("role", "dialog");
  viewer.setAttribute("aria-modal", "true");
  viewer.setAttribute("aria-label", "Photo viewer");
  viewer.setAttribute("aria-hidden", "true");
  viewer.inert = true;

  const dialog = document.createElement("div");
  dialog.className = "photo-viewer-dialog";

  const closeButton = document.createElement("button");
  closeButton.type = "button";
  closeButton.className = "photo-viewer-control photo-viewer-close";
  closeButton.setAttribute("aria-label", "Close photo viewer");
  closeButton.textContent = "×";

  const stage = document.createElement("div");
  stage.className = "photo-viewer-stage";

  const previousButton = document.createElement("button");
  previousButton.type = "button";
  previousButton.className = "photo-viewer-control photo-viewer-previous";
  previousButton.setAttribute("aria-label", "Previous photo");
  previousButton.textContent = "‹";

  const image = document.createElement("img");
  image.className = "photo-viewer-image";
  image.alt = "";
  image.draggable = false;

  const nextButton = document.createElement("button");
  nextButton.type = "button";
  nextButton.className = "photo-viewer-control photo-viewer-next";
  nextButton.setAttribute("aria-label", "Next photo");
  nextButton.textContent = "›";

  const caption = document.createElement("p");
  caption.className = "photo-viewer-caption";
  caption.setAttribute("aria-live", "polite");
  caption.setAttribute("aria-atomic", "true");

  stage.append(previousButton, image, nextButton);
  dialog.append(closeButton, stage, caption);
  viewer.append(dialog);
  document.body.append(viewer);

  let activeIndex = 0;
  let activePhotoLinks = photoLinks;
  let opener = null;
  let imageAnimation = null;

  const showPhoto = (index, direction = 0) => {
    activeIndex = (index + activePhotoLinks.length) % activePhotoLinks.length;
    const link = activePhotoLinks[activeIndex];
    const thumbnail = link.querySelector("img");
    const description = link.nextElementSibling?.textContent.trim() ?? "";

    image.src = link.href;
    image.alt = thumbnail?.alt ?? "";
    caption.textContent = description;
    caption.hidden = !description;
    previousButton.hidden = activePhotoLinks.length < 2;
    nextButton.hidden = activePhotoLinks.length < 2;

    if (direction && !reducedMotion && typeof image.animate === "function") {
      imageAnimation?.cancel();
      imageAnimation = image.animate([
        { opacity: 0, transform: `translateX(${direction * 30}px) scale(0.98)` },
        { opacity: 1, transform: "translateX(0) scale(1)" }
      ], { duration: 280, easing: "cubic-bezier(0.2, 0.75, 0.25, 1)" });
    }
  };

  const closeViewer = () => {
    viewer.classList.remove("is-open");
    viewer.setAttribute("aria-hidden", "true");
    viewer.inert = true;
    document.body.classList.remove("photo-viewer-open");
    opener?.focus({ preventScroll: true });
  };

  photoLinks.forEach(link => {
    link.addEventListener("click", event => {
      event.preventDefault();
      const slideshow = link.closest("[data-facility-slideshow], [data-leadership-slideshow]");
      activePhotoLinks = slideshow
        ? Array.from(slideshow.querySelectorAll(".facility-photo-link, .leadership-photo-link"))
        : photoLinks;
      opener = link;
      showPhoto(activePhotoLinks.indexOf(link));
      viewer.inert = false;
      viewer.setAttribute("aria-hidden", "false");
      viewer.classList.add("is-open");
      document.body.classList.add("photo-viewer-open");
      window.setTimeout(() => {
        if (viewer.classList.contains("is-open")) closeButton.focus({ preventScroll: true });
      }, 50);
    });
  });

  closeButton.addEventListener("click", closeViewer);
  previousButton.addEventListener("click", () => showPhoto(activeIndex - 1, -1));
  nextButton.addEventListener("click", () => showPhoto(activeIndex + 1, 1));

  viewer.addEventListener("click", event => {
    if (event.target === viewer) closeViewer();
  });

  document.addEventListener("keydown", event => {
    if (!viewer.classList.contains("is-open")) return;

    if (event.key === "Escape") {
      closeViewer();
      return;
    }
    if (event.key === "ArrowLeft" && activePhotoLinks.length > 1) {
      showPhoto(activeIndex - 1, -1);
      return;
    }
    if (event.key === "ArrowRight" && activePhotoLinks.length > 1) {
      showPhoto(activeIndex + 1, 1);
      return;
    }
    if (event.key !== "Tab") return;

    const controls = [closeButton, previousButton, nextButton].filter(button => !button.hidden);
    const first = controls[0];
    const last = controls[controls.length - 1];
    if (!viewer.contains(document.activeElement)) {
      event.preventDefault();
      closeButton.focus();
    } else if (event.shiftKey && document.activeElement === first) {
      event.preventDefault();
      last.focus();
    } else if (!event.shiftKey && document.activeElement === last) {
      event.preventDefault();
      first.focus();
    }
  });
})();
