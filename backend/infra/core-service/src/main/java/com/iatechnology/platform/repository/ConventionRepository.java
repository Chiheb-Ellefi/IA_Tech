package com.iatechnology.platform.repository;

import com.iatechnology.platform.entity.Convention;
import com.iatechnology.platform.entity.TypeConvention;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConventionRepository extends JpaRepository<Convention, Long> {

    List<Convention> findByAnnee(Integer annee);

    List<Convention> findByType(TypeConvention type);

    List<Convention> findByAnneeAndType(Integer annee, TypeConvention type);

    List<Convention> findAllByOrderByAnneeDescPartenaireAsc();
}
