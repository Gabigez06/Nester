document.addEventListener("DOMContentLoaded", () => {
    const type = document.querySelector('select[name="type"]');
    const wholeHomePrice = document.querySelector("#precioVivienda");
    const price = wholeHomePrice.querySelector("input");
    const roomConfiguration = document.querySelector("#configuracionHabitaciones");
    const roomCount = document.querySelector("#numeroHabitaciones");
    const roomCountError = document.querySelector("#errorNumeroHabitaciones");
    const roomFields = document.querySelector("#camposHabitaciones");
    const bedrooms = document.querySelector('input[name="bedrooms"]');
    const postalCode = document.querySelector('input[name="postalCode"]');

    function appendField(parent, labelText, name, type, min, step) {
        const label = document.createElement("label");
        const input = document.createElement("input");

        label.textContent = labelText;
        input.type = type;
        input.name = name;
        input.required = true;
        if (min) {
            input.min = min;
        }
        if (step) {
            input.step = step;
        }

        label.appendChild(input);
        parent.appendChild(label);
    }

    function appendRoom(index) {
        const fieldset = document.createElement("fieldset");
        const legend = document.createElement("legend");
        legend.textContent = `Habitación ${index + 1}`;
        fieldset.appendChild(legend);

        appendField(fieldset, "Nombre", "roomNames", "text", null, null);
        appendField(fieldset, "Capacidad de huéspedes", "roomCapacities", "number", "1", "1");
        appendField(fieldset, "Precio por noche (€)", "roomPrices", "number", "0.01", "0.01");
        roomFields.appendChild(fieldset);
    }

    function updateRooms() {
        const total = bedrooms.valueAsNumber;
        const hasLimit = Number.isInteger(total) && total > 0;
        roomCount.max = hasLimit ? String(total) : "";
        const count = roomCount.valueAsNumber;
        let error = "";
        if (!Number.isInteger(count) || count < 1) {
            error = "Debes ofertar al menos una habitación.";
        } else if (hasLimit && count > total) {
            error = `Puedes ofertar como máximo ${total} habitaciones.`;
        }
        roomCount.setCustomValidity(error);
        roomCountError.textContent = error;
        roomCountError.hidden = !error;

        const visibleCount = Number.isInteger(count) && count > 0
            ? Math.min(count, hasLimit ? total : 1)
            : 0;
        while (roomFields.children.length < visibleCount) {
            appendRoom(roomFields.children.length);
        }
        Array.from(roomFields.children).forEach((fieldset, index) => {
            fieldset.disabled = index >= visibleCount;
            fieldset.hidden = fieldset.disabled;
        });
    }

    function updateType() {
        const roomOnly = type.value === "HABITACION";
        wholeHomePrice.hidden = roomOnly;
        price.disabled = roomOnly;
        price.required = !roomOnly;
        roomConfiguration.hidden = !roomOnly;
        roomConfiguration.disabled = !roomOnly;
        if (roomOnly) {
            updateRooms();
        }
    }

    type.addEventListener("change", updateType);
    roomCount.addEventListener("input", updateRooms);
    bedrooms.addEventListener("input", updateRooms);
    postalCode.addEventListener("input", () => {
        postalCode.value = postalCode.value.replace(/[^0-9]/g, "");
    });
    updateType();
});
