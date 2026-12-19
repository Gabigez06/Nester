(() => {
    const countdowns = document.querySelectorAll("[data-seconds-remaining]");

    const pluralized = (amount, singular, plural) =>
        `${amount} ${amount === 1 ? singular : plural}`;

    const render = (element, totalSeconds) => {
        if (totalSeconds <= 0) {
            element.textContent = "Plazo vencido; cancelación automática en curso.";
            return;
        }

        const days = Math.floor(totalSeconds / 86400);
        const hours = Math.floor((totalSeconds % 86400) / 3600);
        const minutes = Math.floor((totalSeconds % 3600) / 60);
        const seconds = totalSeconds % 60;

        element.textContent = `Quedan ${pluralized(days, "día", "días")}, `
            + `${pluralized(hours, "hora", "horas")}, `
            + `${pluralized(minutes, "minuto", "minutos")} y `
            + pluralized(seconds, "segundo", "segundos");
    };

    countdowns.forEach((element) => {
        let remainingSeconds = Number.parseInt(
            element.dataset.secondsRemaining,
            10);

        if (!Number.isFinite(remainingSeconds)) {
            return;
        }

        render(element, remainingSeconds);
        const timer = window.setInterval(() => {
            remainingSeconds = Math.max(0, remainingSeconds - 1);
            render(element, remainingSeconds);
            if (remainingSeconds === 0) {
                window.clearInterval(timer);
            }
        }, 1000);
    });
})();
