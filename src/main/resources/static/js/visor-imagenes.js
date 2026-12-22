document.addEventListener("DOMContentLoaded", () => {
    const visor = document.createElement("dialog");
    visor.className = "visor-imagen";
    visor.setAttribute("aria-label", "Imagen ampliada de la propiedad");

    const cerrar = document.createElement("button");
    cerrar.className = "visor-imagen-cerrar";
    cerrar.type = "button";
    cerrar.setAttribute("aria-label", "Cerrar imagen");
    cerrar.textContent = "×";

    const imagenAmpliada = document.createElement("img");
    imagenAmpliada.className = "visor-imagen-contenido";

    visor.append(cerrar, imagenAmpliada);
    document.body.appendChild(visor);

    function abrirImagen(imagen) {
        imagenAmpliada.src = imagen.currentSrc || imagen.src;
        imagenAmpliada.alt = imagen.alt || "Imagen de la propiedad";
        visor.showModal();
    }

    document.querySelectorAll(".imagen-portada, .galeria-inmueble img")
        .forEach((imagen) => {
            imagen.tabIndex = 0;
            imagen.setAttribute("role", "button");
            imagen.setAttribute("aria-label", "Ampliar imagen");
        });

    document.addEventListener("click", (evento) => {
        const imagen = evento.target.closest(
            ".imagen-portada, .galeria-inmueble img"
        );

        if (imagen) {
            evento.preventDefault();
            evento.stopPropagation();
            abrirImagen(imagen);
        }
    });

    document.addEventListener("keydown", (evento) => {
        const imagen = evento.target.closest?.(
            ".imagen-portada, .galeria-inmueble img"
        );

        if (imagen && (evento.key === "Enter" || evento.key === " ")) {
            evento.preventDefault();
            evento.stopPropagation();
            abrirImagen(imagen);
        }
    });

    cerrar.addEventListener("click", () => visor.close());

    visor.addEventListener("click", (evento) => {
        if (evento.target === visor) {
            visor.close();
        }
    });

    visor.addEventListener("close", () => {
        imagenAmpliada.removeAttribute("src");
    });
});