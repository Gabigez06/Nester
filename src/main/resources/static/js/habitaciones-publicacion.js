document.addEventListener("DOMContentLoaded", () => {
    const offerRooms = document.querySelector("#ofertarHabitaciones");
    const roomConfiguration = document.querySelector("#configuracionHabitaciones");
    const roomCount = document.querySelector("#numeroHabitaciones");
    const roomFields = document.querySelector("#camposHabitaciones");
    const bedrooms = document.querySelector('input[name="bedrooms"]');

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

    function renderRooms() {
        roomFields.replaceChildren();
        const count = Number(roomCount.value);

        if (!offerRooms.checked || !Number.isInteger(count) || count < 1) {
            return;
        }

        for (let index = 0; index < count; index++) {
            const fieldset = document.createElement("fieldset");
            const legend = document.createElement("legend");
            legend.textContent = `Habitación ${index + 1}`;
            fieldset.appendChild(legend);

            appendField(fieldset, "Nombre", "roomNames", "text", null, null);
            appendField(
                fieldset,
                "Capacidad de huéspedes",
                "roomCapacities",
                "number",
                "1",
                "1"
            );
            appendField(
                fieldset,
                "Precio por noche (€)",
                "roomPrices",
                "number",
                "0.01",
                "0.01"
            );
            roomFields.appendChild(fieldset);
        }
    }

    function updateRoomCountLimit() {
        const bedroomCount = Number(bedrooms.value);
        roomCount.max = bedroomCount > 0 ? bedroomCount : 1;
        if (Number(roomCount.value) > Number(roomCount.max)) {
            roomCount.value = roomCount.max;
            renderRooms();
        }
    }

    offerRooms.addEventListener("change", () => {
        roomConfiguration.hidden = !offerRooms.checked;
        roomCount.disabled = !offerRooms.checked;
        roomCount.required = offerRooms.checked;
        updateRoomCountLimit();
        renderRooms();
    });

    roomCount.addEventListener("input", renderRooms);
    bedrooms.addEventListener("input", updateRoomCountLimit);
});
