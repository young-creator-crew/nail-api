package school.sptech.nail_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import school.sptech.nail_api.entity.ServicePhoto;

/** Acessa a imagem associada ao identificador do serviço. */
public interface ServicePhotoRepository extends JpaRepository<ServicePhoto, Long> {}
