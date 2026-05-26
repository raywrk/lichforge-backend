package wrathbrasil.services.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class VipReloadService {

    private final AzerothSoapService soapService;

    @Async
    public void reloadVipAsync() {

        try {

            // pequeno delay opcional
            Thread.sleep(1500);

            soapService.executeCommand("svipreload");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}