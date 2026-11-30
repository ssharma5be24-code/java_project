package com.parksmart.controller;

import java.io.Serializable;

/**
 * A message that survives exactly one redirect (Post/Redirect/Get). Stored in the
 * session by {@link BaseServlet#flash} and removed by {@code alerts.jspf} once shown.
 *
 * @param type    Bootstrap alert type: success, danger, warning, info
 * @param message text shown to the user (escaped by the view)
 */
public record FlashMessage(String type, String message) implements Serializable {

    // Bean-style getters so JSP EL (${flash.type}) can read the record components.
    public String getType() {
        return type;
    }

    public String getMessage() {
        return message;
    }
}
