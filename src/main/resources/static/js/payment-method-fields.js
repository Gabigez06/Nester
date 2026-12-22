(() => {
    const methodSelect = document.querySelector("[data-payment-method]");
    if (!methodSelect) {
        return;
    }

    const updatePaymentFields = () => {
        const selectedMethod = methodSelect.value;
        const activeGroup = selectedMethod.startsWith("TARJETA")
            ? "card"
            : selectedMethod === "PAYPAL"
                ? "paypal"
                : "";

        document.querySelectorAll("[data-method-fields]").forEach((element) => {
            const visible = element.dataset.methodFields === activeGroup;
            element.style.display = visible ? "" : "none";

            element.querySelectorAll("input").forEach((input) => {
                input.disabled = !visible;
                input.required = visible;
            });
        });
    };

    methodSelect.addEventListener("change", updatePaymentFields);
    updatePaymentFields();

    const cardNumberInput = document.querySelector("#cardNumber");
    cardNumberInput?.addEventListener("input", () => {
        const digits = cardNumberInput.value.replace(/\D/g, "").slice(0, 16);
        cardNumberInput.value = digits.match(/.{1,4}/g)?.join(" ") ?? "";
    });

    const expiryInput = document.querySelector("#cardExpiry");
    expiryInput?.addEventListener("input", () => {
        const digits = expiryInput.value.replace(/\D/g, "").slice(0, 4);
        expiryInput.value = digits.length > 2
            ? `${digits.slice(0, 2)}/${digits.slice(2)}`
            : digits.length === 2
                ? `${digits}/`
                : digits;
    });
})();
