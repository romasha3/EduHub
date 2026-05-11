document.addEventListener("DOMContentLoaded", () => {
  document.querySelectorAll(".toggle-password").forEach((icon) => {
    icon.addEventListener("click", () => {
      const input = icon.previousElementSibling;

      if (!input || input.tagName !== "INPUT") {
        return;
      }

      const isPassword = input.type === "password";
      input.type = isPassword ? "text" : "password";

      icon.classList.toggle("bxs-lock-alt", !isPassword);
      icon.classList.toggle("bxs-lock-open-alt", isPassword);
    });
  });
});