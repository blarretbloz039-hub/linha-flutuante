(() => {
  const stage = document.getElementById("stage");
  const line = document.getElementById("line");
  const locate = document.getElementById("locate");
  const unlock = document.getElementById("unlock");
  const status = document.getElementById("status");
  let locked = false;
  let dragging = false;
  let grabOffset = 0;

  const saved = Number(localStorage.getItem("linhaY"));
  if (Number.isFinite(saved) && saved >= 0 && saved <= 1) {
    line.style.top = (saved * 100) + "%";
  }

  line.addEventListener("pointerdown", (event) => {
    if (locked) return;
    dragging = true;
    grabOffset = event.clientY - line.getBoundingClientRect().top - line.offsetHeight / 2;
    line.setPointerCapture(event.pointerId);
    event.preventDefault();
  });

  line.addEventListener("pointermove", (event) => {
    if (!dragging || locked) return;
    const bounds = stage.getBoundingClientRect();
    const y = Math.max(0, Math.min(1,
      (event.clientY - grabOffset - bounds.top) / bounds.height
    ));
    line.style.top = (y * 100) + "%";
    localStorage.setItem("linhaY", String(y));
  });

  const stopDragging = () => { dragging = false; };
  line.addEventListener("pointerup", stopDragging);
  line.addEventListener("pointercancel", stopDragging);

  locate.addEventListener("click", () => {
    locked = true;
    locate.disabled = true;
    unlock.disabled = false;
    status.textContent = "Localização bloqueada";
  });

  unlock.addEventListener("click", () => {
    locked = false;
    locate.disabled = false;
    unlock.disabled = true;
    status.textContent = "Desbloqueada · arraste para mover";
  });
})();