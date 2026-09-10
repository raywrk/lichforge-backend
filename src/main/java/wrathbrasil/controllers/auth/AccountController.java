package wrathbrasil.controllers.auth;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import wrathbrasil.domain.auth.AccountWrathBrasil;
import wrathbrasil.dto.ErrorResponse;
import wrathbrasil.dto.RegisterRequest;
import wrathbrasil.repositories.exeptions.UsernameAlreadyExistsException;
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

