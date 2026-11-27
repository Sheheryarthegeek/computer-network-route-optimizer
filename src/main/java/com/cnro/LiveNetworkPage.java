package com.cnro;

import com.cnro.service.RouteService;
import com.cnro.storage.LocalStorage;

/**
 * Backward compatibility wrapper for LiveNetworkPage.
 */
public class LiveNetworkPage extends com.cnro.ui.pages.LiveNetworkPage {

    public LiveNetworkPage() {
        super(new RouteService(new LocalStorage()));
    }

    public LiveNetworkPage(RouteService routeService) {
        super(routeService);
    }
}
