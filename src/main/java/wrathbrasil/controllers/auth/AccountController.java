package wrathbrasil.controllers.auth;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import wrathbrasil.services.auth.AccountWrathBrasilService;
import wrathbrasil.services.auth.AzerothSoapService;

@RestController
@RequestMapping("/api/players")
public class AccountController {

    @Autowired
    AccountWrathBrasilService service;

    @Autowired
    AzerothSoapService azerothService;

}

