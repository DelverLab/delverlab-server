package com.delverlab.server.design.entity;

import java.util.UUID;

import com.delverlab.server.design.model.NodeControl;
import com.delverlab.server.design.model.Ordering;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "design_nodes")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DesignNodeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "design_version_id", nullable = false, updatable = false)
	private UUID designVersionId;

	@Column(name = "parent_id")
	private UUID parentId;

	@Column(name = "level_id", nullable = false)
	private UUID levelId;

	@Column(nullable = false)
	private int position;

	private String name;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.NAMED_ENUM)
	@Column(nullable = false, columnDefinition = "node_control")
	private NodeControl control;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.NAMED_ENUM)
	@Column(name = "child_ordering", nullable = false, columnDefinition = "ordering")
	private Ordering childOrdering;

	@Column(nullable = false)
	private int repetitions;

	public DesignNodeEntity(
			UUID designVersionId,
			UUID parentId,
			UUID levelId,
			int position,
			String name,
			NodeControl control,
			Ordering childOrdering,
			int repetitions
	) {
		this.designVersionId = designVersionId;
		this.parentId = parentId;
		this.levelId = levelId;
		this.position = position;
		this.name = name;
		this.control = control;
		this.childOrdering = childOrdering;
		this.repetitions = repetitions;
	}

}
