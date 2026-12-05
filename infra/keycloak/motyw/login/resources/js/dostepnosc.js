// Dostępny Kampus
// Author: Myroslav Hryniuka
// Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko

// Tytuł karty z nagłówka strony i nazwy realmu (WCAG 2.4.2).
document.addEventListener("DOMContentLoaded", () => {
  const heading = document.getElementById("kc-page-title")?.textContent.trim();
  const realm = document.getElementById("kc-header-wrapper")?.textContent.trim();
  if (heading && realm) {
    document.title = `${heading} – ${realm}`;
  }
});
