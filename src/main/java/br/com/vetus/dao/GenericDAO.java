package br.com.vetus.dao;

import java.util.List;

public interface GenericDAO<T> {
    void salvar(T entidade);
    void atualizar(T entidade);
    void excluir(Long id);
    T buscarPorId(Long id);
    List<T> listarTodos();
}
