package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.catalogossistema;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "catalogo_sistema")
class EntradaCatalogo {
    enum Formato { SELECCION_UNICA, SELECCION_MULTIPLE, TEXTO, NUMERO, PRECIO }

    @Id UUID id;
    @Column(nullable = false, length = 30, updatable = false) String grupo;
    @Column(nullable = false, length = 100) String nombre;
    @Enumerated(EnumType.STRING)
    @Column(length = 30) Formato formato;
    boolean activo;
    @Version long version;

    protected EntradaCatalogo() {}

    EntradaCatalogo(String grupo) {
        this.id = UUID.randomUUID();
        this.grupo = grupo;
        this.activo = true;
    }
}
