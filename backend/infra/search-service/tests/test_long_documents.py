"""Thèses et documents longs : sommaire, liste des figures, page de garde HAL, titres en majuscules."""
import re

import pymupdf

from app import enrich, extraction

BODY = ("Les images de coupes transversales de grumes permettent d'estimer la qualité du bois. "
        "Nous détectons la moelle puis les cernes de croissance avec une transformée adaptée. "
        "La segmentation des noeuds repose sur un réseau de neurones entraîné sur des coupes annotées. "
        "Les résultats montrent une bonne précision sur des grumes de douglas et de chêne. ")


def thesis_pdf(tmp_path):
    doc = pymupdf.open()
    cover = doc.new_page()
    cover.insert_textbox((60, 60, 540, 780), "\n".join([
        "HAL Id: tel-00000000", "Éléments pour l'analyse et le traitement d'images du bois", "Jean Exemple",
        "To cite this version: Jean Exemple. Thèse. 2022.",
        "HAL is a multi-disciplinary open access archive for the deposit and dissemination of research documents."]), fontsize=11)
    toc = doc.new_page()
    toc.insert_textbox((60, 60, 540, 780), "Table des matières\n" + "\n".join(
        f"{n}.{k} Partie numéro {k} sur les cernes . . . . . . . . . . . . . . {10 * n + k}"
        for n in range(1, 4) for k in range(1, 6)) + "\nRésumé . . . . . . . . . . . . . . . 5", fontsize=10)
    figures = doc.new_page()
    figures.insert_textbox((60, 60, 540, 780), "Liste des figures\n" + "\n".join(
        f"1.{k} Image d'une coupe numéro {k} . . . . . . . . . . . . {20 + k}" for k in range(1, 12)), fontsize=10)
    for n in range(3):
        page = doc.new_page()
        page.insert_textbox((60, 60, 540, 780), "\n".join([
            "LA SEGMENTATION DES IMAGES PAR SEUILLAGE DES NIVEAUX DE GRIS 1) INTRODUCTION.",
            BODY * 3, "Figure 2.1 Image d'origine et composantes de couleur de la coupe.", BODY]), fontsize=10)
    path = tmp_path / "these.pdf"
    path.write_bytes(doc.tobytes())
    return path


def test_toc_cover_and_headings_never_reach_summary_or_abstract(tmp_path):
    data = extraction.extract(thesis_pdf(tmp_path), "THESE")
    assert data["resume_fr"] is None                      # « Résumé . . . 5 » du sommaire n'est pas un résumé
    text = " ".join(p["texte"] for p in data["passages"])
    assert ". . ." not in text and "Partie numéro" not in text
    summary = enrich.extractive_summary(data["passages"], "fr", title=data["titre"])
    assert summary and "cernes de croissance" in summary
    for bad in ("SEUILLAGE", "HAL", "To cite", "Figure 2.1", ". . ."):
        assert bad not in summary, bad
    sentences = [s for s in re.split(r"(?<=\.)\s+", summary) if s]
    assert len(sentences) == len(set(sentences))            # pas de phrase répétée
    assert "douglas et d'estimer" not in summary            # pas de phrase recollée à cause du chevauchement


def test_generic_words_are_not_keywords():
    words = enrich.auto_keywords("Analyse des cernes", "Par exemple la figure montre la composante. " * 5 +
                                 "Les cernes du bois et la moelle du bois. " * 5, "fr")
    assert not {"exemple", "figure", "composante"} & set(words)
    assert "cernes" in " ".join(words)


def test_figure_text_before_abstract_is_dropped(tmp_path):
    doc = pymupdf.open()
    page = doc.new_page()
    page.insert_textbox((60, 60, 540, 780), "\n".join([
        "Deep Residual Learning for Image Recognition", "Kaiming He  Jian Sun", "Abstract",
        "training error (%) Deeper neural networks are more difficult to train. We present a residual learning "
        "framework to ease the training of networks that are substantially deeper than those used previously.",
        "1. Introduction", "Deep convolutional networks have led to breakthroughs. " * 20]), fontsize=10)
    path = tmp_path / "a.pdf"
    path.write_bytes(doc.tobytes())
    assert extraction.extract(path)["resume_en"].startswith("Deeper neural networks")


def first_page(tmp_path, lines, gaps=None):
    doc = pymupdf.open()
    page = doc.new_page()
    page.insert_text((60, 80), lines[0], fontsize=18)
    y = 110
    for line in lines[1:]:
        if isinstance(line, tuple):                       # noms séparés par de grands espaces
            for k, name in enumerate(line):
                page.insert_text((60 + 150 * k, y), name, fontsize=10)
        else:
            page.insert_text((60, y), line, fontsize=10)
        y += 16
    page.insert_textbox((60, y + 10, 540, 780), "Deep networks are studied here. " * 40, fontsize=10)
    path = tmp_path / "p.pdf"
    path.write_bytes(doc.tobytes())
    return extraction.extract(path)


def test_authors_read_below_the_title(tmp_path):
    data = first_page(tmp_path, ["Deep Residual Learning for Image Recognition",
                                 ("Kaiming He", "Xiangyu Zhang", "Jian Sun"), "Microsoft Research",
                                 "{kahe, jiansun}@microsoft.com", "arXiv:1512.03385v1 [cs.CV] 10 Dec 2015", "Abstract"])
    assert data["auteurs_texte"] == ["Kaiming He", "Xiangyu Zhang", "Jian Sun"]
    assert data["doi"] == "10.48550/arXiv.1512.03385"


def test_footnotes_capitals_and_subtitles(tmp_path):
    data = first_page(tmp_path, ["Segmentation of medical images with graphs", "An Overview For Enthusiasts",
                                 "Amira Ben Salah1, Karim TRABELSI2*", "1 Université de Tunis El Manar, LIMTIC",
                                 "Proceedings of the 2025 Conference on Image Processing", "Abstract"])
    assert data["auteurs_texte"] == ["Amira Ben Salah", "Karim Trabelsi"]
    assert data["venue"].startswith("Proceedings of the 2025 Conference")


def test_thesis_cover_without_title_only_trusts_par(tmp_path):
    doc = pymupdf.open()
    page = doc.new_page()
    y = 60
    for text, size in [("* J", 30), ("THESE", 16), ("présentée à", 10), ("L'UNIVERSITE DES SCIENCES DE LILLE", 12),
                       ("par", 10), ("BIBLIOTHEQUE", 6), ("Christian ROBE", 12), ("SEGMENTATION D'IMAGES PAR", 12),
                       ("ANALYSE DE CONNEXITE", 12), ("APPLICATION AU CONTROLE QUALITE EN", 11), ("PRODUCTION HORTICOLE", 11)]:
        page.insert_text((60, y), text, fontsize=size)
        y += 30
    page.insert_text((300, 60 + 30 * 5 + 2), "SECTION DE SCIENCES", fontsize=6)   # tampon sur la ligne du nom
    page.insert_textbox((60, y, 540, 800), "Les images sont segmentées par seuillage. " * 30, fontsize=10)
    path = tmp_path / "t.pdf"
    path.write_bytes(doc.tobytes())
    assert extraction.extract(path, "THESE")["auteurs_texte"] == ["Christian Robe"]


def test_figure_captions_are_not_summary_sentences():
    for caption in ["De gauche à droite : l'image d'origine en 27 1.4 Image d'une loutre à droite.",
                    "En (a) l'image d'origine, en (b) la segmentation manuelle de la grume, en (c) le résultat final.",
                    "La figure montre le résultat 73 2.9 Exemple d'une image utilisée dans l'article de référence."]:
        assert not enrich.usable_sentence(caption), caption
    assert enrich.usable_sentence("Le seuillage est efficace si une seule image est à traiter dans la chaîne.")


def test_thesis_cover_without_par_uses_firstname_SURNAME(tmp_path):
    doc = pymupdf.open()
    page = doc.new_page()
    y = 60
    for text, size in [("* J", 30), ("THESE", 16), ("présentée à", 10), ("L'UNIVERSITE DES SCIENCES ET TECHNIQUES DE LILLE", 12),
                       ("pour obtenir le titre de", 10), ("DOCTEUR", 12), ("Spécialité : Automatique", 11),
                       ("Christian ROBE", 12), ("SEGMENTATION D'IMAGES PAR", 12), ("ANALYSE DE CONNEXITE", 12)]:
        page.insert_text((60, y), text, fontsize=size)
        y += 30
    page.insert_textbox((60, y, 540, 800), "Les images sont segmentées par seuillage. " * 30, fontsize=10)
    path = tmp_path / "t2.pdf"
    path.write_bytes(doc.tobytes())
    assert extraction.extract(path, "THESE")["auteurs_texte"] == ["Christian Robe"]


def test_cover_debris_is_not_the_title(tmp_path):
    doc = pymupdf.open()
    page = doc.new_page()
    y = 60
    for text, size in [("* J", 30), ("50 3F6", 22), ("THESE", 18), ("présentée à", 10), ("pour obtenir le titre de", 10),
                       ("DOCTEUR", 12),
                       ("L'UNIVERSITE DES SCIENCES ET TECHNIQUES DE LILLE", 12), ("Christian ROBE", 12),
                       ("SEGMENTATION D'IMAGES PAR", 15), ("ANALYSE DE CONNEXITE", 15),
                       ("APPLICATION AU CONTROLE QUALITE EN", 13), ("PRODUCTION HORTICOLE", 13),
                       ("Soutenue publiquement le 7 octobre 1991 devant la commission d'examen :", 10),
                       ("Messieurs P. VIDAL Président", 10), ("P. BAYLOU Rapporteur", 10), ("J. LUCAS Rapporteur", 10)]:
        page.insert_text((60, y), text, fontsize=size)
        y += 30
    page.insert_textbox((60, y, 540, 800), "Les images sont segmentées par seuillage. " * 30, fontsize=10)
    path = tmp_path / "t3.pdf"
    path.write_bytes(doc.tobytes())
    data = extraction.extract(path, "THESE")
    assert data["titre"].startswith("Segmentation d'images par analyse de connexite")
    assert data["auteurs_texte"] == ["Christian Robe"]
