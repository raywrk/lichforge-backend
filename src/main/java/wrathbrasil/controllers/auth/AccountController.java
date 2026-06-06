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

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        try {
            AccountWrathBrasil created = service.createPendingAccount(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (UsernameAlreadyExistsException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse(e.getMessage()) {
                    });
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Erro inesperado: " + e.getMessage()));
        }
    }

    @GetMapping("/confirm")
    public ResponseEntity<?> confirm(@RequestParam("token") String token) {
        try {
            String message = service.confirmAccount(token);
            azerothService.executeCommand("svipreload");
            return ResponseEntity.ok(message); // 200 OK com mensagem de sucesso
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse(e.getMessage()) {
                    });
        }
    }
}

